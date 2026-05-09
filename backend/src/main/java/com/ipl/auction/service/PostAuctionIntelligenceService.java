package com.ipl.auction.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ipl.auction.model.AuctionRoom;
import com.ipl.auction.model.Player;
import com.ipl.auction.model.Team;
import com.ipl.auction.model.TeamPlayer;
import com.ipl.auction.model.TeamPostAuctionInsight;
import com.ipl.auction.model.User;
import com.ipl.auction.dto.AuctionUpdateMessage;
import com.ipl.auction.repository.AuctionRoomRepository;
import com.ipl.auction.repository.PlayerRepository;
import com.ipl.auction.repository.TeamPlayerRepository;
import com.ipl.auction.repository.TeamPostAuctionInsightRepository;
import com.ipl.auction.repository.TeamRepository;
import com.ipl.auction.repository.UserRepository;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PostAuctionIntelligenceService {

	private final TeamRepository teamRepository;
	private final TeamPlayerRepository teamPlayerRepository;
	private final PlayerRepository playerRepository;
	private final UserRepository userRepository;
	private final AuctionRoomRepository roomRepository;
	private final TeamPostAuctionInsightRepository insightRepository;
	private final SimpMessagingTemplate messagingTemplate;
	private final ObjectMapper objectMapper;

	@Value("${openrouter.api.key:}")
	private String openRouterApiKey;

	@Value("${openrouter.model:meta-llama/llama-3.2-3b-instruct:free}")
	private String openRouterModel;

	private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().build();

	@Transactional
	public void generateAndPersistRoomInsights(Long roomId) {
		AuctionRoom room = roomRepository.findById(roomId).orElse(null);
		if (room == null) {
			return;
		}

		room.setInsightGenerationStatus("GENERATING");
		room.setInsightGenerationMessage("Generating post-auction intelligence.");
		roomRepository.save(room);

		List<Team> teams = teamRepository.findByRoomId(roomId);
		if (teams.isEmpty()) {
			return;
		}

		Map<Long, ScoreComponents> teamScores = new HashMap<>();
		List<TeamPostAuctionInsight> insights = new ArrayList<>();
		boolean persistenceError = false;

		for (Team team : teams) {
			User owner = userRepository.findById(team.getUserId()).orElse(null);
			if (owner == null) {
				continue;
			}

			List<TeamPlayer> squadRefs = teamPlayerRepository.findByTeamId(team.getId());
			List<PlayerWithPrice> squad = new ArrayList<>();
			for (TeamPlayer ref : squadRefs) {
				Player player = playerRepository.findById(ref.getPlayerId()).orElse(null);
				if (player != null) {
					squad.add(new PlayerWithPrice(player, ref.getBoughtFor()));
				}
			}

			ScoreComponents scoreComponents = computeScoreComponents(squad, team);
			teamScores.put(team.getId(), scoreComponents);

			TeamInsightPayload aiPayload = fetchAiInsights(owner.getUsername(), squad, scoreComponents);
			TeamInsightPayload safePayload = sanitizePayload(aiPayload, squad, scoreComponents);

			TeamPostAuctionInsight insight = insightRepository.findByTeamId(team.getId()).orElse(new TeamPostAuctionInsight());
			insight.setRoomId(roomId);
			insight.setTeamId(team.getId());
			insight.setBattingFirstXiJson(writeXiPlayers(toXiPlayerEntries(safePayload.getPlayingXiBattingFirst(), squad)));
			insight.setBowlingFirstXiJson(writeXiPlayers(toXiPlayerEntries(safePayload.getPlayingXiBowlingFirst(), squad)));
			insight.setImpactPlayerBattingFirst(safePayload.getImpactPlayerBattingFirst());
			insight.setImpactPlayerBowlingFirst(safePayload.getImpactPlayerBowlingFirst());
			insight.setStrengthsJson(writeList(safePayload.getStrengths()));
			insight.setWeaknessesJson(writeList(safePayload.getWeaknesses()));
			insight.setAiSummary(safePayload.getSummary());
			insight.setGeneratedModel(openRouterModel);
			insight.setBattingStrengthScore(round2(scoreComponents.getBattingStrength()));
			insight.setBowlingStrengthScore(round2(scoreComponents.getBowlingStrength()));
			insight.setBalanceScore(round2(scoreComponents.getBalanceScore()));
			insight.setBudgetEfficiencyScore(round2(scoreComponents.getBudgetEfficiency()));
			insight.setGeneratedAt(LocalDateTime.now());
			insights.add(insight);
		}

		if (insights.isEmpty()) {
			room.setInsightGenerationStatus("FAILED");
			room.setInsightGenerationMessage("No eligible teams found for insight generation.");
			roomRepository.save(room);
			messagingTemplate.convertAndSend("/topic/room/" + room.getRoomCode(),
					AuctionUpdateMessage.builder()
							.type("INSIGHTS_READY")
							.message("Post-auction intelligence failed to generate. Showing statistical fallback.")
							.build());
			return;
		}

		Map<Long, Double> normalizedWinProbabilities = normalizeWinProbabilities(teamScores);
		for (TeamPostAuctionInsight insight : insights) {
			insight.setWinProbability(round2(normalizedWinProbabilities.getOrDefault(insight.getTeamId(), 0.0)));
		}

		for (TeamPostAuctionInsight insight : insights) {
			try {
				insightRepository.save(insight);
			} catch (Exception ex) {
				persistenceError = true;
			}
		}

		if (persistenceError) {
			room.setInsightGenerationStatus("FAILED");
			room.setInsightGenerationMessage("Some AI insights could not be stored. Statistical fallback is available.");
		} else {
			room.setInsightGenerationStatus("COMPLETED");
			room.setInsightGenerationMessage("Post-auction intelligence generated successfully.");
		}
		roomRepository.save(room);
		messagingTemplate.convertAndSend("/topic/room/" + room.getRoomCode(),
				AuctionUpdateMessage.builder()
						.type("INSIGHTS_READY")
						.message(persistenceError
								? "Intelligence partially generated. Showing available insights with fallback."
								: "Post-auction intelligence is ready.")
						.build());
	}

	@Transactional(readOnly = true)
	public TeamInsightView buildTeamInsightView(Team team) {
		List<TeamPlayer> squadRefs = teamPlayerRepository.findByTeamId(team.getId());
		List<PlayerWithPrice> squad = new ArrayList<>();
		for (TeamPlayer ref : squadRefs) {
			Player player = playerRepository.findById(ref.getPlayerId()).orElse(null);
			if (player != null) {
				squad.add(new PlayerWithPrice(player, ref.getBoughtFor()));
			}
		}

		ScoreComponents scoreComponents = computeScoreComponents(squad, team);
		TeamInsightPayload fallback = buildFallbackInsights(squad, scoreComponents);
		List<XiPlayerEntry> fallbackBattingXi = toXiPlayerEntries(fallback.getPlayingXiBattingFirst(), squad);
		List<XiPlayerEntry> fallbackBowlingXi = toXiPlayerEntries(fallback.getPlayingXiBowlingFirst(), squad);

		TeamPostAuctionInsight stored = insightRepository.findByTeamId(team.getId()).orElse(null);
		if (stored == null) {
			return TeamInsightView.builder()
					.playingXiBattingFirst(fallbackBattingXi)
					.playingXiBowlingFirst(fallbackBowlingXi)
					.impactPlayerBattingFirst(fallback.getImpactPlayerBattingFirst())
					.impactPlayerBowlingFirst(fallback.getImpactPlayerBowlingFirst())
					.strengths(fallback.getStrengths())
					.weaknesses(fallback.getWeaknesses())
					.battingStrengthScore(round2(scoreComponents.getBattingStrength()))
					.bowlingStrengthScore(round2(scoreComponents.getBowlingStrength()))
					.balanceScore(round2(scoreComponents.getBalanceScore()))
					.budgetEfficiencyScore(round2(scoreComponents.getBudgetEfficiency()))
					.winProbability(0.0)
					.summary(fallback.getSummary())
					.generatedModel("computed-fallback")
					.generatedAt(LocalDateTime.now())
					.build();
		}

		List<XiPlayerEntry> battingXi = readXiPlayers(stored.getBattingFirstXiJson(), squad);
		List<XiPlayerEntry> bowlingXi = readXiPlayers(stored.getBowlingFirstXiJson(), squad);
		if (battingXi.size() != 11) {
			battingXi = fallbackBattingXi;
		}
		if (bowlingXi.size() != 11) {
			bowlingXi = fallbackBowlingXi;
		}
		battingXi = toXiPlayerEntries(orderXiByScenario(battingXi.stream().map(XiPlayerEntry::getName).toList(), squad, false), squad);
		bowlingXi = toXiPlayerEntries(orderXiByScenario(bowlingXi.stream().map(XiPlayerEntry::getName).toList(), squad, true), squad);

		String impactBatting = sanitizeImpactForXi(stored.getImpactPlayerBattingFirst(), squad, battingXi.stream().map(XiPlayerEntry::getName).toList(), true);
		String impactBowling = sanitizeImpactForXi(stored.getImpactPlayerBowlingFirst(), squad, bowlingXi.stream().map(XiPlayerEntry::getName).toList(), false);
		List<String> strengths = readStructuredList(stored.getStrengthsJson(), fallback.getStrengths());
		List<String> weaknesses = readStructuredList(stored.getWeaknessesJson(), fallback.getWeaknesses());
		String summary = sanitizeSummary(stored.getAiSummary(), fallback.getSummary());

		// Repair malformed legacy records so subsequent reads are always valid JSON/text.
		stored.setBattingFirstXiJson(writeXiPlayers(battingXi));
		stored.setBowlingFirstXiJson(writeXiPlayers(bowlingXi));
		stored.setImpactPlayerBattingFirst(impactBatting);
		stored.setImpactPlayerBowlingFirst(impactBowling);
		stored.setStrengthsJson(writeList(strengths));
		stored.setWeaknessesJson(writeList(weaknesses));
		stored.setAiSummary(summary);
		if (stored.getGeneratedModel() == null || stored.getGeneratedModel().isBlank()) {
			stored.setGeneratedModel("computed-fallback");
		}
		insightRepository.save(stored);

		return TeamInsightView.builder()
				.playingXiBattingFirst(battingXi)
				.playingXiBowlingFirst(bowlingXi)
				.impactPlayerBattingFirst(impactBatting)
				.impactPlayerBowlingFirst(impactBowling)
				.strengths(strengths)
				.weaknesses(weaknesses)
				.battingStrengthScore(defaultZero(stored.getBattingStrengthScore()))
				.bowlingStrengthScore(defaultZero(stored.getBowlingStrengthScore()))
				.balanceScore(defaultZero(stored.getBalanceScore()))
				.budgetEfficiencyScore(defaultZero(stored.getBudgetEfficiencyScore()))
				.winProbability(defaultZero(stored.getWinProbability()))
				.summary(summary)
				.generatedModel(stored.getGeneratedModel())
				.generatedAt(stored.getGeneratedAt())
				.build();
	}

	private TeamInsightPayload sanitizePayload(TeamInsightPayload input, List<PlayerWithPrice> squad, ScoreComponents scoreComponents) {
		TeamInsightPayload fallback = buildFallbackInsights(squad, scoreComponents);
		if (input == null) {
			return fallback;
		}

		List<String> battingXi = sanitizeXi(input.getPlayingXiBattingFirst(), squad);
		List<String> bowlingXi = sanitizeXi(input.getPlayingXiBowlingFirst(), squad);
		if (battingXi.size() != 11) {
			battingXi = fallback.getPlayingXiBattingFirst();
		}
		if (bowlingXi.size() != 11) {
			bowlingXi = fallback.getPlayingXiBowlingFirst();
		}

		// Always post-process AI/fallback XIs to enforce realistic cricket batting order.
		battingXi = orderXiByScenario(battingXi, squad, false);
		bowlingXi = orderXiByScenario(bowlingXi, squad, true);

		String impactBatting = sanitizeImpactForXi(input.getImpactPlayerBattingFirst(), squad, battingXi, true);
		String impactBowling = sanitizeImpactForXi(input.getImpactPlayerBowlingFirst(), squad, bowlingXi, false);
		List<String> strengths = sanitizeInsightPoints(ensureMinList(input.getStrengths(), fallback.getStrengths()), fallback.getStrengths());
		List<String> weaknesses = sanitizeInsightPoints(ensureMinList(input.getWeaknesses(), fallback.getWeaknesses()), fallback.getWeaknesses());
		String summary = sanitizeSummary(input.getSummary(), fallback.getSummary());

		return TeamInsightPayload.builder()
				.playingXiBattingFirst(battingXi)
				.playingXiBowlingFirst(bowlingXi)
				.impactPlayerBattingFirst(impactBatting)
				.impactPlayerBowlingFirst(impactBowling)
				.strengths(strengths)
				.weaknesses(weaknesses)
				.summary(summary)
				.build();
	}

	private TeamInsightPayload fetchAiInsights(String teamName, List<PlayerWithPrice> squad, ScoreComponents scoreComponents) {
		TeamInsightPayload fallback = buildFallbackInsights(squad, scoreComponents);

		if (openRouterApiKey == null || openRouterApiKey.isBlank()) {
			return fallback;
		}

		try {
			ObjectNode payload = objectMapper.createObjectNode();
			payload.put("model", openRouterModel);
			payload.put("temperature", 0.35);

			ArrayNode messages = payload.putArray("messages");
			messages.addObject()
					.put("role", "system")
					.put("content", "You are a cricket strategy analyst. Return ONLY valid JSON with no markdown or prose.");
			messages.addObject()
					.put("role", "user")
					.put("content", buildPrompt(teamName, squad));

			HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create("https://openrouter.ai/api/v1/chat/completions"))
					.header("Authorization", "Bearer " + openRouterApiKey)
					.header("Content-Type", "application/json")
					.header("HTTP-Referer", "http://localhost:8080")
					.header("X-Title", "IPL Auction Intelligence")
					.POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
					.build();

			HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				return fallback;
			}

			JsonNode root = objectMapper.readTree(response.body());
			String content = root.path("choices").path(0).path("message").path("content").asText("");
			if (content.isBlank()) {
				return fallback;
			}

			JsonNode parsed = objectMapper.readTree(stripCodeFences(content));

			TeamInsightPayload parsedPayload = TeamInsightPayload.builder()
					.playingXiBattingFirst(sanitizeXi(readStringListNode(parsed.get("playingXiBattingFirst")), squad))
					.playingXiBowlingFirst(sanitizeXi(readStringListNode(parsed.get("playingXiBowlingFirst")), squad))
					.impactPlayerBattingFirst(parsed.path("impactPlayerBattingFirst").asText(""))
					.impactPlayerBowlingFirst(parsed.path("impactPlayerBowlingFirst").asText(""))
					.strengths(ensureMinList(readStringListNode(parsed.get("strengths")), fallback.getStrengths()))
					.weaknesses(ensureMinList(readStringListNode(parsed.get("weaknesses")), fallback.getWeaknesses()))
					.summary(blankToDefault(parsed.path("summary").asText(""), fallback.getSummary()))
					.build();

			if (parsedPayload.getPlayingXiBattingFirst().size() != 11) {
				parsedPayload.setPlayingXiBattingFirst(fallback.getPlayingXiBattingFirst());
			}
			if (parsedPayload.getPlayingXiBowlingFirst().size() != 11) {
				parsedPayload.setPlayingXiBowlingFirst(fallback.getPlayingXiBowlingFirst());
			}

			return parsedPayload;
		} catch (Exception e) {
			return fallback;
		}
	}

	private String buildPrompt(String teamName, List<PlayerWithPrice> squad) throws IOException {
		ArrayNode playersNode = objectMapper.createArrayNode();
		for (PlayerWithPrice p : squad) {
			ObjectNode row = playersNode.addObject();
			row.put("name", p.player.getName());
			row.put("role", p.player.getRole());
			row.put("country", p.player.getCountry());
			row.put("performanceScore", defaultZero(p.player.getPerformanceScore()));
			row.put("runs", p.player.getRuns() == null ? 0 : p.player.getRuns());
			row.put("wickets", p.player.getWickets() == null ? 0 : p.player.getWickets());
			row.put("strikeRate", p.player.getStrikeRate() == null ? 0 : p.player.getStrikeRate());
			row.put("priceCr", defaultZero(p.boughtFor));
		}

		String playersJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(playersNode);
		return """
				Build realistic post-auction cricket insights for team: %s.

				TEAM SQUAD JSON:
				%s

				Rules:
				- Return strict JSON only (no markdown).
				- Use only players from provided list.
				- Each Playing XI must have exactly 11 unique player names.
				- Prefer realistic role balance and match scenarios.

				Output schema:
				{
				  "playingXiBattingFirst": ["11 player names"],
				  "playingXiBowlingFirst": ["11 player names"],
				  "impactPlayerBattingFirst": "player name",
				  "impactPlayerBowlingFirst": "player name",
				  "strengths": ["3-5 concise points"],
				  "weaknesses": ["3-5 concise points"],
				  "summary": "short strategic summary"
				}
				""".formatted(teamName, playersJson);
	}

	private ScoreComponents computeScoreComponents(List<PlayerWithPrice> squad, Team team) {
		if (squad.isEmpty()) {
			return new ScoreComponents(0, 0, 0, 0);
		}

		double battingRaw = 0.0;
		double bowlingRaw = 0.0;
		int batters = 0;
		int bowlers = 0;
		int allRounders = 0;
		int keepers = 0;
		int overseas = 0;

		double totalPerf = 0.0;
		double totalSpent = 0.0;

		for (PlayerWithPrice pw : squad) {
			Player p = pw.player;
			double perf = defaultZero(p.getPerformanceScore());
			totalPerf += perf;
			totalSpent += defaultZero(pw.boughtFor);

			double runsSignal = (p.getRuns() == null ? 0 : p.getRuns()) / 1500.0 * 20.0;
			double wicketsSignal = (p.getWickets() == null ? 0 : p.getWickets()) / 120.0 * 20.0;
			double srSignal = (p.getStrikeRate() == null ? 0 : Math.max(0, p.getStrikeRate() - 100)) / 100.0 * 10.0;

			String role = p.getRole() == null ? "" : p.getRole().trim().toLowerCase();
			switch (role) {
				case "batsman" -> {
					batters++;
					battingRaw += perf + runsSignal + srSignal;
				}
				case "bowler" -> {
					bowlers++;
					bowlingRaw += perf + wicketsSignal;
				}
				case "all-rounder" -> {
					allRounders++;
					battingRaw += perf * 0.65 + runsSignal;
					bowlingRaw += perf * 0.65 + wicketsSignal;
				}
				case "wicketkeeper" -> {
					keepers++;
					battingRaw += perf * 0.8 + runsSignal + srSignal;
				}
				default -> {
					battingRaw += perf * 0.5;
					bowlingRaw += perf * 0.5;
				}
			}

			if (!"india".equalsIgnoreCase(p.getCountry())) {
				overseas++;
			}
		}

		double battingStrength = clampToHundred((battingRaw / Math.max(1, squad.size() * 18.0)) * 100.0);
		double bowlingStrength = clampToHundred((bowlingRaw / Math.max(1, squad.size() * 18.0)) * 100.0);

		double roleBalancePenalty = Math.abs(batters - 6) * 5.0
				+ Math.abs(bowlers - 6) * 5.0
				+ Math.abs(allRounders - 3) * 6.0;
		double keeperPenalty = keepers == 0 ? 20.0 : Math.max(0, keepers - 2) * 8.0;
		double overseasPenalty = overseas > 8 ? (overseas - 8) * 6.0 : 0.0;
		double balanceScore = clampToHundred(100.0 - roleBalancePenalty - keeperPenalty - overseasPenalty);

		double spent = totalSpent > 0 ? totalSpent : Math.max(1.0, defaultZero(team.getTotalSpent()));
		double budgetEfficiency = clampToHundred((totalPerf / Math.max(1.0, spent)) * 12.0);

		return new ScoreComponents(battingStrength, bowlingStrength, balanceScore, budgetEfficiency);
	}

	private Map<Long, Double> normalizeWinProbabilities(Map<Long, ScoreComponents> teamScores) {
		Map<Long, Double> weighted = new HashMap<>();
		double total = 0.0;

		for (Map.Entry<Long, ScoreComponents> entry : teamScores.entrySet()) {
			ScoreComponents score = entry.getValue();
			double composite = score.battingStrength * 0.35
					+ score.bowlingStrength * 0.35
					+ score.balanceScore * 0.20
					+ score.budgetEfficiency * 0.10;
			composite = Math.max(0.0, composite);
			weighted.put(entry.getKey(), composite);
			total += composite;
		}

		Map<Long, Double> probabilities = new HashMap<>();
		if (weighted.isEmpty()) {
			return probabilities;
		}

		if (total <= 0.0) {
			double equal = 100.0 / weighted.size();
			for (Long teamId : weighted.keySet()) {
				probabilities.put(teamId, equal);
			}
			return probabilities;
		}

		for (Map.Entry<Long, Double> entry : weighted.entrySet()) {
			probabilities.put(entry.getKey(), (entry.getValue() / total) * 100.0);
		}
		return probabilities;
	}

	private TeamInsightPayload buildFallbackInsights(List<PlayerWithPrice> squad, ScoreComponents scoreComponents) {
		List<String> battingXi = selectXi(squad, false);
		List<String> bowlingXi = selectXi(squad, true);

		String impactBatting = pickImpactPlayer(squad, true, battingXi);
		String impactBowling = pickImpactPlayer(squad, false, bowlingXi);

		List<String> strengths = new ArrayList<>();
		if (scoreComponents.getBattingStrength() >= 70) {
			strengths.add("Strong batting core with consistent run-production potential.");
		}
		if (scoreComponents.getBowlingStrength() >= 70) {
			strengths.add("Bowling unit has strong wicket-taking depth.");
		}
		if (scoreComponents.getBalanceScore() >= 70) {
			strengths.add("Balanced squad composition across core roles.");
		}
		if (scoreComponents.getBudgetEfficiency() >= 70) {
			strengths.add("High value extraction relative to auction spend.");
		}
		if (strengths.isEmpty()) {
			strengths.add("Top players provide reliable match-winning upside.");
			strengths.add("Tactical flexibility available through role mix.");
			strengths.add("Competitive squad depth for changing conditions.");
		}

		List<String> weaknesses = new ArrayList<>();
		if (scoreComponents.getBattingStrength() < 55) {
			weaknesses.add("Batting unit may struggle if top order collapses early.");
		}
		if (scoreComponents.getBowlingStrength() < 55) {
			weaknesses.add("Bowling attack lacks consistent wicket-taking support.");
		}
		if (scoreComponents.getBalanceScore() < 55) {
			weaknesses.add("Role distribution appears imbalanced for varied conditions.");
		}
		if (scoreComponents.getBudgetEfficiency() < 55) {
			weaknesses.add("Auction spend appears high relative to projected output.");
		}
		if (weaknesses.isEmpty()) {
			weaknesses.add("Bench depth quality may vary against top opposition.");
			weaknesses.add("Middle-over control could decide close games.");
			weaknesses.add("Execution under pressure remains a key variable.");
		}

		return TeamInsightPayload.builder()
				.playingXiBattingFirst(battingXi)
				.playingXiBowlingFirst(bowlingXi)
				.impactPlayerBattingFirst(impactBatting)
				.impactPlayerBowlingFirst(impactBowling)
				.strengths(strengths)
				.weaknesses(weaknesses)
				.summary("A balanced, data-informed XI with scenario-specific impact substitutions.")
				.build();
	}

	private List<String> selectXi(List<PlayerWithPrice> squad, boolean bowlingFirst) {
		if (squad.isEmpty()) {
			return List.of();
		}

		List<PlayerWithPrice> sorted = new ArrayList<>(squad);
		sorted.sort(Comparator.comparingDouble(this::playerPriority).reversed());

		List<String> selectedNames = new ArrayList<>();
		Set<String> selected = new HashSet<>();

		int targetBowlers = bowlingFirst ? 5 : 4;
		int targetAllRounders = bowlingFirst ? 3 : 2;
		int targetKeepers = 1;

		addByPredicate(sorted, selectedNames, selected, this::isWicketkeeper, targetKeepers);
		addByPredicate(sorted, selectedNames, selected, this::isBatsman, 4);
		addByPredicate(sorted, selectedNames, selected, this::isAllRounder, targetAllRounders);
		addByPredicate(sorted, selectedNames, selected, this::isBowler, targetBowlers);

		for (PlayerWithPrice pw : sorted) {
			if (selectedNames.size() >= 11) break;
			String name = safeName(pw);
			if (name != null && selected.add(name.toLowerCase())) {
				selectedNames.add(name);
			}
		}

		if (selectedNames.size() > 11) {
			selectedNames = selectedNames.subList(0, 11);
		}

		return orderXiByScenario(selectedNames, squad, bowlingFirst);
	}

	private void addByPredicate(List<PlayerWithPrice> sorted, List<String> xi, Set<String> selected,
							 java.util.function.Predicate<PlayerWithPrice> predicate, int target) {
		for (PlayerWithPrice pw : sorted) {
			if (xi.size() >= 11 || target <= 0) break;
			if (!predicate.test(pw)) continue;
			String name = safeName(pw);
			if (name != null && selected.add(name.toLowerCase())) {
				xi.add(name);
				target--;
			}
		}
	}

	private String pickImpactPlayer(List<PlayerWithPrice> squad, boolean battingScenario, List<String> xiNames) {
		if (squad.isEmpty()) {
			return "";
		}

		Set<String> xiSet = new HashSet<>();
		for (String name : xiNames == null ? List.<String>of() : xiNames) {
			if (name != null) {
				xiSet.add(name.trim().toLowerCase());
			}
		}

		List<PlayerWithPrice> candidates = squad.stream()
				.filter(pw -> {
					String n = safeName(pw);
					return n != null && !xiSet.contains(n.toLowerCase());
				})
				.toList();

		if (candidates.isEmpty()) {
			candidates = new ArrayList<>(squad);
		}

		final boolean battingScenarioFinal = battingScenario;
		return candidates.stream()
				.max(Comparator.comparingDouble(pw -> {
					if (battingScenarioFinal) {
						double finisherBoost = isFinisherProfile(pw) ? 15.0 : 0.0;
						double batBoost = isBatsman(pw) ? 8.0 : 0.0;
						double wkPenalty = isWicketkeeper(pw) ? -2.0 : 0.0;
						return battingScore(pw) + finisherBoost + batBoost + wkPenalty;
					}
					double bowlBoost = (isBowler(pw) || isBowlingHeavyAllRounder(pw)) ? 12.0 : 0.0;
					return bowlingScore(pw) + bowlBoost;
				}))
				.map(this::safeName)
				.orElse("");
	}

	private double playerPriority(PlayerWithPrice pw) {
		double base = defaultZero(pw.player.getPerformanceScore());
		double roleBonus = isTopOrderProfile(pw) ? 8.0 : 0.0;
		roleBonus += isFinisherProfile(pw) ? 5.0 : 0.0;
		roleBonus += isBowlingHeavyAllRounder(pw) ? 4.0 : 0.0;
		return base + battingScore(pw) * 0.45 + bowlingScore(pw) * 0.45 + roleBonus;
	}

	private List<String> sanitizeXi(List<String> suggested, List<PlayerWithPrice> squad) {
		if (suggested == null || suggested.isEmpty()) {
			return List.of();
		}
		Set<String> validNames = new HashSet<>();
		for (PlayerWithPrice pw : squad) {
			String name = safeName(pw);
			if (name != null) {
				validNames.add(name.toLowerCase());
			}
		}

		List<String> clean = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (String name : suggested) {
			if (name == null) continue;
			String n = name.trim();
			if (n.isEmpty()) continue;
			if (!validNames.contains(n.toLowerCase())) continue;
			if (seen.add(n.toLowerCase())) {
				clean.add(n);
				if (clean.size() == 11) break;
			}
		}
		return clean;
	}

	private String sanitizeImpactForXi(String impact, List<PlayerWithPrice> squad, List<String> xiNames, boolean battingScenario) {
		Set<String> xiSet = new HashSet<>();
		for (String name : xiNames == null ? List.<String>of() : xiNames) {
			if (name != null) {
				xiSet.add(name.trim().toLowerCase());
			}
		}
		if (impact != null && !impact.isBlank()) {
			for (PlayerWithPrice pw : squad) {
				String name = safeName(pw);
				if (name != null && name.equalsIgnoreCase(impact.trim()) && !xiSet.contains(name.toLowerCase())) {
					return name;
				}
			}
		}
		return pickImpactPlayer(squad, battingScenario, xiNames);
	}

	private List<String> orderXiByScenario(List<String> selectedNames, List<PlayerWithPrice> squad, boolean bowlingFirst) {
		Map<String, PlayerWithPrice> byName = new HashMap<>();
		for (PlayerWithPrice pw : squad) {
			String name = safeName(pw);
			if (name != null) {
				byName.put(name.toLowerCase(), pw);
			}
		}

		List<PlayerWithPrice> players = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (String name : selectedNames == null ? List.<String>of() : selectedNames) {
			if (name == null) continue;
			String key = name.trim().toLowerCase();
			if (key.isBlank() || !seen.add(key)) continue;
			PlayerWithPrice pw = byName.get(key);
			if (pw != null) {
				players.add(pw);
			}
		}

		if (players.size() < 11) {
			List<PlayerWithPrice> remaining = new ArrayList<>(squad);
			remaining.sort(Comparator.comparingDouble(this::playerPriority).reversed());
			for (PlayerWithPrice pw : remaining) {
				String name = safeName(pw);
				if (name == null) continue;
				String key = name.toLowerCase();
				if (seen.add(key)) {
					players.add(pw);
					if (players.size() == 11) break;
				}
			}
		}

		if (players.size() > 11) {
			players = new ArrayList<>(players.subList(0, 11));
		}

		return buildOrderedLineup(players, bowlingFirst).stream()
				.map(this::safeName)
				.filter(n -> n != null && !n.isBlank())
				.toList();
	}

	private List<PlayerWithPrice> buildOrderedLineup(List<PlayerWithPrice> players, boolean bowlingFirst) {
		List<PlayerWithPrice> lineup = new ArrayList<>();
		Set<String> used = new HashSet<>();

		List<PlayerWithPrice> sortedBat = new ArrayList<>(players);
		sortedBat.sort(Comparator.comparingDouble(this::battingScore).reversed());

		List<PlayerWithPrice> sortedBowl = new ArrayList<>(players);
		sortedBowl.sort(Comparator.comparingDouble(this::bowlingScore).reversed());

		// 1-2: Openers (top-order batters only)
		addBest(lineup, used, sortedBat, pw -> isOpenerCandidate(pw) && !isWicketkeeper(pw), 2);
		addBest(lineup, used, sortedBat, pw -> isTopOrderProfile(pw) && !isBowler(pw) && !isWicketkeeper(pw), 2 - lineup.size());

		// 3-5: Top/middle order batters + batting-heavy all-rounders
		addBest(lineup, used, sortedBat, pw -> !isBowler(pw) && (isBatsman(pw) || isBattingHeavyAllRounder(pw) || isWicketkeeper(pw)), 5 - lineup.size());

		// 6-7: Finishers and all-rounders; wicketkeeper preferably here.
		addBest(lineup, used, sortedBat, pw -> isFinisherProfile(pw) || isAllRounder(pw) || isWicketkeeper(pw), 7 - lineup.size());

		// 8-11: Bowlers and bowling-heavy all-rounders
		int bowlersTailTarget = bowlingFirst ? 5 : 4;
		addBest(lineup, used, sortedBowl, pw -> isBowler(pw) || isBowlingHeavyAllRounder(pw), Math.min(11, 7 + bowlersTailTarget) - lineup.size());

		// Fill remaining slots by overall priority while preserving realism.
		List<PlayerWithPrice> sortedOverall = new ArrayList<>(players);
		sortedOverall.sort(Comparator.comparingDouble(this::playerPriority).reversed());
		addBest(lineup, used, sortedOverall, pw -> true, 11 - lineup.size());

		lineup = enforceLineupValidation(lineup, bowlingFirst);
		return lineup;
	}

	private void addBest(List<PlayerWithPrice> lineup, Set<String> used, List<PlayerWithPrice> source,
					 java.util.function.Predicate<PlayerWithPrice> predicate, int count) {
		if (count <= 0) return;
		for (PlayerWithPrice pw : source) {
			if (lineup.size() >= 11 || count <= 0) break;
			String name = safeName(pw);
			if (name == null) continue;
			if (used.contains(name.toLowerCase())) continue;
			if (!predicate.test(pw)) continue;
			lineup.add(pw);
			used.add(name.toLowerCase());
			count--;
		}
	}

	private List<PlayerWithPrice> enforceLineupValidation(List<PlayerWithPrice> lineup, boolean bowlingFirst) {
		List<PlayerWithPrice> out = new ArrayList<>(lineup);

		// No wicketkeeper at position 1 unless unavoidable.
		if (out.size() >= 1 && isWicketkeeper(out.get(0))) {
			swapFromIndex(out, 0, 1, 7, pw -> !isWicketkeeper(pw) && !isBowler(pw));
		}

		// Keep wicketkeeper around 4-7 when possible.
		int wkIndex = indexOf(out, this::isWicketkeeper);
		if (wkIndex >= 0 && (wkIndex < 3 || wkIndex > 6)) {
			swapIntoRange(out, wkIndex, 3, 6, pw -> !isBowler(pw));
		}

		// No pure bowler in top 5.
		for (int i = 0; i < Math.min(5, out.size()); i++) {
			if (isBowler(out.get(i))) {
				swapFromIndex(out, i, Math.max(5, i + 1), out.size() - 1, pw -> !isBowler(pw));
			}
		}

		// No top-order batter at 10-11.
		for (int i = Math.max(9, out.size() - 2); i < out.size(); i++) {
			if (i >= 0 && isTopOrderProfile(out.get(i))) {
				swapFromIndex(out, i, 5, Math.min(8, out.size() - 1), pw -> isBowler(pw) || isBowlingHeavyAllRounder(pw) || isFinisherProfile(pw));
			}
		}

		// Bowling-first validation: ensure at least 4-5 bowling options.
		if (bowlingFirst) {
			int bowlingCount = (int) out.stream().filter(pw -> isBowler(pw) || isBowlingHeavyAllRounder(pw)).count();
			if (bowlingCount < 4) {
				List<PlayerWithPrice> bowlers = new ArrayList<>(out);
				bowlers.sort(Comparator.comparingDouble(this::bowlingScore).reversed());
				for (PlayerWithPrice candidate : bowlers) {
					if (bowlingCount >= 4) break;
					if (isBowler(candidate) || isBowlingHeavyAllRounder(candidate)) {
						int idx = out.indexOf(candidate);
						if (idx >= 0 && idx < 7) {
							swapIntoRange(out, idx, 7, out.size() - 1, pw -> !isBowler(pw));
							bowlingCount = (int) out.stream().filter(pw -> isBowler(pw) || isBowlingHeavyAllRounder(pw)).count();
						}
					}
				}
			}
		}

		return out;
	}

	private int indexOf(List<PlayerWithPrice> players, java.util.function.Predicate<PlayerWithPrice> predicate) {
		for (int i = 0; i < players.size(); i++) {
			if (predicate.test(players.get(i))) return i;
		}
		return -1;
	}

	private void swapIntoRange(List<PlayerWithPrice> players, int from, int start, int end,
						   java.util.function.Predicate<PlayerWithPrice> replaceCondition) {
		if (from < 0 || from >= players.size()) return;
		int s = Math.max(0, start);
		int e = Math.min(end, players.size() - 1);
		for (int i = s; i <= e; i++) {
			if (replaceCondition.test(players.get(i))) {
				PlayerWithPrice temp = players.get(i);
				players.set(i, players.get(from));
				players.set(from, temp);
				return;
			}
		}
	}

	private void swapFromIndex(List<PlayerWithPrice> players, int from, int start, int end,
					   java.util.function.Predicate<PlayerWithPrice> predicate) {
		if (from < 0 || from >= players.size()) return;
		int s = Math.max(0, start);
		int e = Math.min(end, players.size() - 1);
		for (int i = s; i <= e; i++) {
			if (predicate.test(players.get(i))) {
				PlayerWithPrice temp = players.get(i);
				players.set(i, players.get(from));
				players.set(from, temp);
				return;
			}
		}
	}

	private boolean isBatsman(PlayerWithPrice pw) {
		String role = safeRole(pw);
		return role.contains("batsman");
	}

	private boolean isBowler(PlayerWithPrice pw) {
		String role = safeRole(pw);
		return role.contains("bowler");
	}

	private boolean isAllRounder(PlayerWithPrice pw) {
		String role = safeRole(pw);
		return role.contains("all-rounder") || role.contains("allrounder") || role.contains("all rounder");
	}

	private boolean isWicketkeeper(PlayerWithPrice pw) {
		String role = safeRole(pw);
		return role.contains("wicketkeeper") || role.contains("keeper");
	}

	private boolean isBattingHeavyAllRounder(PlayerWithPrice pw) {
		if (!isAllRounder(pw)) return false;
		return battingScore(pw) >= bowlingScore(pw);
	}

	private boolean isBowlingHeavyAllRounder(PlayerWithPrice pw) {
		if (!isAllRounder(pw)) return false;
		return bowlingScore(pw) > battingScore(pw);
	}

	private boolean isTopOrderProfile(PlayerWithPrice pw) {
		if (isBowler(pw)) return false;
		double runs = defaultZero(asDouble(pw.player.getRuns()));
		double bat = battingScore(pw);
		return isBatsman(pw) || isBattingHeavyAllRounder(pw) || (bat >= 55 && runs >= 250);
	}

	private boolean isOpenerCandidate(PlayerWithPrice pw) {
		if (isBowler(pw) || isWicketkeeper(pw)) return false;
		if (!isTopOrderProfile(pw)) return false;
		return battingScore(pw) >= 52;
	}

	private boolean isFinisherProfile(PlayerWithPrice pw) {
		String name = safeName(pw) == null ? "" : safeName(pw).toLowerCase();
		if (name.matches(".*(dhoni|russell|pollard|hardik|jadeja|tewatia|dube|karthik|miller|stoinis|samson).*")) {
			return true;
		}
		double strike = defaultZero(pw.player.getStrikeRate());
		double runs = defaultZero(asDouble(pw.player.getRuns()));
		return strike >= 140 && runs <= 800;
	}

	private double battingScore(PlayerWithPrice pw) {
		Player p = pw.player;
		double perf = defaultZero(p.getPerformanceScore());
		double runs = defaultZero(asDouble(p.getRuns()));
		double strike = defaultZero(p.getStrikeRate());
		double score = perf * 0.55 + runs * 0.06 + strike * 0.20;
		if (isBatsman(pw)) score += 12.0;
		if (isWicketkeeper(pw)) score += 6.0;
		if (isBattingHeavyAllRounder(pw)) score += 8.0;
		if (isFinisherProfile(pw)) score += 4.0;
		return score;
	}

	private double bowlingScore(PlayerWithPrice pw) {
		Player p = pw.player;
		double perf = defaultZero(p.getPerformanceScore());
		double wickets = defaultZero(asDouble(p.getWickets()));
		double score = perf * 0.5 + wickets * 1.7;
		if (isBowler(pw)) score += 14.0;
		if (isBowlingHeavyAllRounder(pw)) score += 8.0;
		return score;
	}

	private String safeRole(PlayerWithPrice pw) {
		if (pw == null || pw.player == null || pw.player.getRole() == null) return "";
		return pw.player.getRole().trim().toLowerCase();
	}

	private String safeName(PlayerWithPrice pw) {
		if (pw == null || pw.player == null || pw.player.getName() == null) return null;
		String name = pw.player.getName().trim();
		return name.isBlank() ? null : name;
	}

	private List<String> ensureMinList(List<String> input, List<String> fallback) {
		if (input == null || input.size() < 2) {
			return fallback;
		}
		return input;
	}

	private String stripCodeFences(String raw) {
		String trimmed = raw.trim();
		if (trimmed.startsWith("```") && trimmed.endsWith("```")) {
			String noStart = trimmed.replaceFirst("^```[a-zA-Z0-9]*", "").trim();
			return noStart.substring(0, Math.max(0, noStart.length() - 3)).trim();
		}
		return trimmed;
	}

	private String writeList(List<String> values) {
		try {
			return objectMapper.writeValueAsString(values == null ? List.of() : values);
		} catch (IOException e) {
			return "[]";
		}
	}

	private String writeXiPlayers(List<XiPlayerEntry> values) {
		try {
			return objectMapper.writeValueAsString(values == null ? List.of() : values);
		} catch (IOException e) {
			return "[]";
		}
	}

	private List<String> readStringList(String json) {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		try {
			return objectMapper.readValue(json, new TypeReference<>() {});
		} catch (IOException e) {
			return List.of();
		}
	}

	private List<XiPlayerEntry> toXiPlayerEntries(List<String> names, List<PlayerWithPrice> squad) {
		Map<String, PlayerWithPrice> byName = new HashMap<>();
		for (PlayerWithPrice pw : squad) {
			if (pw.player.getName() != null) {
				byName.put(pw.player.getName().trim().toLowerCase(), pw);
			}
		}

		List<XiPlayerEntry> entries = new ArrayList<>();
		for (String name : names == null ? List.<String>of() : names) {
			if (name == null || name.isBlank()) continue;
			PlayerWithPrice pw = byName.get(name.trim().toLowerCase());
			if (pw == null) continue;
			entries.add(XiPlayerEntry.builder()
					.name(pw.player.getName())
					.role(pw.player.getRole())
					.country(pw.player.getCountry())
					.performanceScore(defaultZero(pw.player.getPerformanceScore()))
					.boughtFor(defaultZero(pw.boughtFor))
					.build());
		}
		return entries;
	}

	private List<XiPlayerEntry> readXiPlayers(String json, List<PlayerWithPrice> squad) {
		if (json == null || json.isBlank()) {
			return List.of();
		}
		Map<String, PlayerWithPrice> byName = new HashMap<>();
		for (PlayerWithPrice pw : squad) {
			if (pw.player.getName() != null) {
				byName.put(pw.player.getName().trim().toLowerCase(), pw);
			}
		}

		try {
			JsonNode root = objectMapper.readTree(json);
			if (!root.isArray()) {
				return List.of();
			}
			List<XiPlayerEntry> parsed = new ArrayList<>();
			Set<String> seen = new HashSet<>();
			for (JsonNode node : root) {
				String name = "";
				if (node.isTextual()) {
					name = node.asText("").trim();
				} else if (node.isObject()) {
					name = node.path("name").asText(node.path("playerName").asText(""));
					name = name.trim();
				}
				if (name.isBlank()) continue;
				PlayerWithPrice pw = byName.get(name.toLowerCase());
				if (pw == null || !seen.add(pw.player.getName().toLowerCase())) continue;
				parsed.add(XiPlayerEntry.builder()
						.name(pw.player.getName())
						.role(pw.player.getRole())
						.country(pw.player.getCountry())
						.performanceScore(defaultZero(pw.player.getPerformanceScore()))
						.boughtFor(defaultZero(pw.boughtFor))
						.build());
				if (parsed.size() == 11) {
					break;
				}
			}
			return parsed;
		} catch (IOException ex) {
			return List.of();
		}
	}

	private List<String> readStructuredList(String raw, List<String> fallback) {
		List<String> parsed = readStringList(raw);
		parsed = sanitizeInsightPoints(parsed, fallback);
		if (!parsed.isEmpty()) {
			return parsed;
		}
		if (raw != null && !raw.isBlank()) {
			String[] tokens = raw.split("[\\n;,]");
			List<String> fromText = new ArrayList<>();
			for (String token : tokens) {
				String cleaned = token == null ? "" : token.trim();
				if (isMeaningfulText(cleaned)) {
					fromText.add(cleaned);
				}
			}
			if (!fromText.isEmpty()) {
				return fromText;
			}
		}
		return fallback;
	}

	private List<String> sanitizeInsightPoints(List<String> values, List<String> fallback) {
		List<String> cleaned = new ArrayList<>();
		for (String value : values == null ? List.<String>of() : values) {
			String v = value == null ? "" : value.trim();
			if (isMeaningfulText(v)) {
				cleaned.add(v);
			}
		}
		if (cleaned.isEmpty()) {
			return fallback;
		}
		return cleaned;
	}

	private boolean isMeaningfulText(String value) {
		if (value == null || value.isBlank()) {
			return false;
		}
		String trimmed = value.trim();
		if (trimmed.matches("^[0-9]+(\\.[0-9]+)?$")) {
			return false;
		}
		return trimmed.length() >= 3;
	}

	private String sanitizeSummary(String summary, String fallback) {
		if (!isMeaningfulText(summary)) {
			return fallback;
		}
		return summary.trim();
	}

	private List<String> readStringListNode(JsonNode node) {
		if (node == null || !node.isArray()) {
			return List.of();
		}
		List<String> values = new ArrayList<>();
		for (JsonNode item : node) {
			if (item.isTextual()) {
				values.add(item.asText().trim());
			}
		}
		return values;
	}

	private String blankToDefault(String value, String fallback) {
		if (value == null || value.isBlank()) {
			return fallback;
		}
		return value;
	}

	private Double asDouble(Number value) {
		return value == null ? 0.0 : value.doubleValue();
	}

	private double defaultZero(Double value) {
		return value == null ? 0.0 : value;
	}

	private double clampToHundred(double value) {
		return Math.max(0.0, Math.min(100.0, value));
	}

	private double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	@Data
	@AllArgsConstructor
	private static class PlayerWithPrice {
		private Player player;
		private Double boughtFor;
	}

	@Data
	@AllArgsConstructor
	private static class ScoreComponents {
		private double battingStrength;
		private double bowlingStrength;
		private double balanceScore;
		private double budgetEfficiency;
	}

	@Data
	@Builder
	private static class TeamInsightPayload {
		private List<String> playingXiBattingFirst;
		private List<String> playingXiBowlingFirst;
		private String impactPlayerBattingFirst;
		private String impactPlayerBowlingFirst;
		private List<String> strengths;
		private List<String> weaknesses;
		private String summary;
	}

	@Data
	@Builder
	public static class TeamInsightView {
		private List<XiPlayerEntry> playingXiBattingFirst;
		private List<XiPlayerEntry> playingXiBowlingFirst;
		private String impactPlayerBattingFirst;
		private String impactPlayerBowlingFirst;
		private List<String> strengths;
		private List<String> weaknesses;
		private double battingStrengthScore;
		private double bowlingStrengthScore;
		private double balanceScore;
		private double budgetEfficiencyScore;
		private double winProbability;
		private String summary;
		private String generatedModel;
		private LocalDateTime generatedAt;
	}

	@Data
	@Builder
	public static class XiPlayerEntry {
		private String name;
		private String role;
		private String country;
		private double performanceScore;
		private double boughtFor;
	}
}
