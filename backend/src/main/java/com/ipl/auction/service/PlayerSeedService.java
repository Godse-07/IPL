package com.ipl.auction.service;

import com.ipl.auction.model.Player;
import com.ipl.auction.repository.PlayerRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlayerSeedService {
    
    private final PlayerRepository playerRepository;

    @PostConstruct
    public void seedData() {
        List<Player> existing = playerRepository.findAll();
        if (!existing.isEmpty()) {
            boolean needsMigration = existing.stream().anyMatch(p -> p.getBasePrice() > 1000);
            if (needsMigration) {
                for (Player p : existing) {
                    if (p.getBasePrice() > 1000) {
                        p.setBasePrice(p.getBasePrice() / 10000000.0);
                        playerRepository.save(p);
                    }
                }
            }
        }

        if (playerRepository.count() == 0) {
            playerRepository.saveAll(List.of(

                    // ─── MARQUEE PLAYERS ───────────────────────────────────────────────────────

                    // India – Batsmen
                    new Player(null, "Virat Kohli",         "Batsman",      "India",       2.0,  false, false, "Marquee",  237, 7263,  4,  130.02, 95.5),
                    new Player(null, "Rohit Sharma",         "Batsman",      "India",       2.0,  false, false, "Marquee",  243, 6211, 15,  130.04, 94.0),
                    new Player(null, "Suryakumar Yadav",     "Batsman",      "India",       2.0,  false, false, "Marquee",  139, 3249,  0,  143.30, 96.0),
                    new Player(null, "Shubman Gill",         "Batsman",      "India",       1.5,  false, false, "Marquee",   91, 2790,  0,  134.00, 91.0),
                    new Player(null, "Ruturaj Gaikwad",      "Batsman",      "India",       1.5,  false, false, "Marquee",   52, 1797,  0,  135.50, 90.0),
                    new Player(null, "KL Rahul",             "Wicketkeeper", "India",       2.0,  false, false, "Marquee",  132, 4163,  0,  136.30, 93.0),
                    new Player(null, "Rishabh Pant",         "Wicketkeeper", "India",       2.0,  false, false, "Marquee",   98, 2838,  0,  147.90, 93.0),
                    new Player(null, "MS Dhoni",             "Wicketkeeper", "India",       1.5,  false, false, "Marquee",  250, 5082,  0,  135.92, 88.0),
                    new Player(null, "Sanju Samson",         "Wicketkeeper", "India",       1.5,  false, false, "Marquee",  152, 3888,  0,  137.10, 90.0),
                    new Player(null, "Hardik Pandya",        "All-rounder",  "India",       2.0,  false, false, "Marquee",  123, 2309, 53,  145.80, 92.0),
                    new Player(null, "Ravindra Jadeja",      "All-rounder",  "India",       1.5,  false, false, "Marquee",  226, 2677,152,  128.50, 93.5),
                    new Player(null, "Jasprit Bumrah",       "Bowler",       "India",       2.0,  false, false, "Marquee",  120,   57,145,  100.00, 98.0),
                    new Player(null, "Mohammed Shami",       "Bowler",       "India",       1.5,  false, false, "Marquee",  110,   75,127,   90.00, 93.0),
                    new Player(null, "Mohammed Siraj",       "Bowler",       "India",       1.5,  false, false, "Marquee",   95,   38,105,   88.00, 91.5),

                    // Australia
                    new Player(null, "Mitchell Starc",       "Bowler",       "Australia",   2.0,  false, false, "Marquee",   27,  286, 34,  105.00, 92.5),
                    new Player(null, "Pat Cummins",          "All-rounder",  "Australia",   2.0,  false, false, "Marquee",   42,  359, 45,  140.00, 90.0),
                    new Player(null, "David Warner",         "Batsman",      "Australia",   1.5,  false, false, "Marquee",  176, 6397,  0,  139.90, 91.0),
                    new Player(null, "Glenn Maxwell",        "All-rounder",  "Australia",   1.5,  false, false, "Marquee",  124, 2719, 31,  157.62, 91.5),
                    new Player(null, "Travis Head",          "Batsman",      "Australia",   1.5,  false, false, "Marquee",   62, 2035,  8,  163.00, 91.0),

                    // England
                    new Player(null, "Jos Buttler",          "Wicketkeeper", "England",     2.0,  false, false, "Marquee",  107, 3582,  0,  148.80, 94.0),
                    new Player(null, "Ben Stokes",           "All-rounder",  "England",     1.5,  false, false, "Marquee",   43,  920, 28,  134.00, 88.5),
                    new Player(null, "Jonny Bairstow",       "Wicketkeeper", "England",     1.0,  false, false, "Marquee",  101, 2992,  0,  143.00, 89.0),

                    // South Africa
                    new Player(null, "Kagiso Rabada",        "Bowler",       "South Africa",1.5,  false, false, "Marquee",   69,  138,106,   95.00, 92.0),
                    new Player(null, "Quinton de Kock",      "Wicketkeeper", "South Africa",1.5,  false, false, "Marquee",  107, 3237,  0,  136.00, 90.5),
                    new Player(null, "David Miller",         "Batsman",      "South Africa",1.0,  false, false, "Marquee",  113, 2714,  0,  143.00, 89.0),
                    new Player(null, "Heinrich Klaasen",     "Wicketkeeper", "South Africa",1.5,  false, false, "Marquee",   57, 1714,  0,  177.00, 92.0),
                    new Player(null, "Anrich Nortje",        "Bowler",       "South Africa",1.5,  false, false, "Marquee",   50,   18, 68,   88.00, 91.0),
                    new Player(null, "Marco Jansen",         "All-rounder",  "South Africa",1.0,  false, false, "Marquee",   33,  244, 38,  118.00, 88.0),

                    // Afghanistan / West Indies / New Zealand
                    new Player(null, "Rashid Khan",          "Bowler",       "Afghanistan", 2.0,  false, false, "Marquee",  109,  313,139,  137.20, 96.0),
                    new Player(null, "Sunil Narine",         "All-rounder",  "West Indies", 1.5,  false, false, "Marquee",  162, 1046,163,  159.60, 94.5),
                    new Player(null, "Andre Russell",        "All-rounder",  "West Indies", 1.5,  false, false, "Marquee",  117, 2097, 88,  178.60, 93.0),
                    new Player(null, "Nicholas Pooran",      "Wicketkeeper", "West Indies", 1.5,  false, false, "Marquee",   84, 2268,  0,  163.40, 91.5),
                    new Player(null, "Kane Williamson",      "Batsman",      "New Zealand", 1.0,  false, false, "Marquee",   77, 2101,  0,  126.00, 87.0),
                    new Player(null, "Trent Boult",          "Bowler",       "New Zealand", 1.5,  false, false, "Marquee",   88,   15,105,   92.00, 91.0),

                    // ─── REGULAR PLAYERS ──────────────────────────────────────────────────────

                    // India – Batsmen / WK
                    new Player(null, "Faf du Plessis",       "Batsman",      "South Africa",1.0,  false, false, "Regular",  130, 4133,  0,  134.10, 87.0),
                    new Player(null, "Ishan Kishan",         "Wicketkeeper", "India",       1.0,  false, false, "Regular",  105, 2644,  0,  136.50, 88.0),
                    new Player(null, "Shreyas Iyer",         "Batsman",      "India",       1.5,  false, false, "Regular",  115, 3119,  0,  128.60, 88.5),
                    new Player(null, "Tilak Varma",          "Batsman",      "India",       1.0,  false, false, "Regular",   38, 1051,  0,  141.00, 87.5),
                    new Player(null, "Rinku Singh",          "Batsman",      "India",       1.0,  false, false, "Regular",   55, 1215,  0,  161.70, 88.0),
                    new Player(null, "Yashasvi Jaiswal",     "Batsman",      "India",       1.5,  false, false, "Regular",   42, 1422,  0,  163.00, 90.0),
                    new Player(null, "Abhishek Sharma",      "All-rounder",  "India",       1.0,  false, false, "Regular",   49, 1202,  9,  158.00, 87.0),
                    new Player(null, "Prabhsimran Singh",    "Batsman",      "India",       0.5,  false, false, "Regular",   28,  753,  0,  152.00, 84.0),
                    new Player(null, "Dhruv Jurel",          "Wicketkeeper", "India",       0.5,  false, false, "Regular",   20,  436,  0,  138.00, 82.0),
                    new Player(null, "Jitesh Sharma",        "Wicketkeeper", "India",       0.5,  false, false, "Regular",   35,  701,  0,  155.00, 83.5),

                    // India – All-rounders
                    new Player(null, "Axar Patel",           "All-rounder",  "India",       1.0,  false, false, "Regular",  113, 1214, 92,  141.50, 89.0),
                    new Player(null, "Washington Sundar",    "All-rounder",  "India",       0.75, false, false, "Regular",   73,  888, 56,  128.00, 86.5),
                    new Player(null, "Venkatesh Iyer",       "All-rounder",  "India",       1.0,  false, false, "Regular",   72, 1567, 20,  140.00, 86.0),
                    new Player(null, "Shivam Dube",          "All-rounder",  "India",       1.0,  false, false, "Regular",   68, 1302, 20,  153.00, 86.5),
                    new Player(null, "Nitish Kumar Reddy",   "All-rounder",  "India",       0.5,  false, false, "Regular",   22,  534,  8,  145.00, 82.0),
                    new Player(null, "Riyan Parag",          "All-rounder",  "India",       0.5,  false, false, "Regular",   52,  988, 12,  146.00, 83.0),
                    new Player(null, "Shahbaz Ahmed",        "All-rounder",  "India",       0.5,  false, false, "Regular",   62,  719, 45,  131.00, 83.0),

                    // India – Bowlers
                    new Player(null, "Yuzvendra Chahal",     "Bowler",       "India",       1.0,  false, false, "Regular",  145,   37,187,   85.00, 92.0),
                    new Player(null, "Kuldeep Yadav",        "Bowler",       "India",       1.0,  false, false, "Regular",   82,   28,107,   87.00, 90.0),
                    new Player(null, "Arshdeep Singh",       "Bowler",       "India",       1.0,  false, false, "Regular",   65,   24, 78,   90.00, 89.5),
                    new Player(null, "Avesh Khan",           "Bowler",       "India",       0.75, false, false, "Regular",   60,   18, 69,   88.00, 85.0),
                    new Player(null, "Shardul Thakur",       "All-rounder",  "India",       0.75, false, false, "Regular",   93,  680, 91,  126.00, 85.5),
                    new Player(null, "T Natarajan",          "Bowler",       "India",       0.5,  false, false, "Regular",   69,   12, 77,   83.00, 84.5),
                    new Player(null, "Deepak Chahar",        "Bowler",       "India",       0.75, false, false, "Regular",   79,  158, 82,   91.00, 85.0),
                    new Player(null, "Mukesh Kumar",         "Bowler",       "India",       0.5,  false, false, "Regular",   35,    8, 41,   82.00, 82.0),
                    new Player(null, "Khaleel Ahmed",        "Bowler",       "India",       0.5,  false, false, "Regular",   74,   15, 77,   80.00, 83.0),
                    new Player(null, "Umesh Yadav",          "Bowler",       "India",       0.5,  false, false, "Regular",  140,   73,166,   85.00, 84.0),
                    new Player(null, "Sandeep Sharma",       "Bowler",       "India",       0.5,  false, false, "Regular",  125,   27,135,   79.00, 83.5),
                    new Player(null, "Varun Chakravarthy",   "Bowler",       "India",       0.75, false, false, "Regular",   66,   14, 82,   87.00, 87.0),
                    new Player(null, "Ravi Bishnoi",         "Bowler",       "India",       0.75, false, false, "Regular",   52,   18, 65,   95.00, 86.5),
                    new Player(null, "Akash Deep",           "Bowler",       "India",       0.5,  false, false, "Regular",   30,   10, 36,   83.00, 82.5),
                    new Player(null, "Mayank Yadav",         "Bowler",       "India",       0.5,  false, false, "Regular",   16,    4, 21,   85.00, 82.0),
                    new Player(null, "Tushar Deshpande",     "Bowler",       "India",       0.5,  false, false, "Regular",   44,   19, 54,   84.00, 82.0),

                    // Australia
                    new Player(null, "Marcus Stoinis",       "All-rounder",  "Australia",   1.0,  false, false, "Regular",   82, 1478, 39,  136.00, 86.0),
                    new Player(null, "Matthew Wade",         "Wicketkeeper", "Australia",   0.75, false, false, "Regular",  100, 2176,  0,  131.00, 84.5),
                    new Player(null, "Steve Smith",          "Batsman",      "Australia",   1.0,  false, false, "Regular",   89, 2462,  0,  121.00, 85.5),
                    new Player(null, "Josh Hazlewood",       "Bowler",       "Australia",   1.0,  false, false, "Regular",   36,   14, 47,   86.00, 88.0),
                    new Player(null, "Cameron Green",        "All-rounder",  "Australia",   1.0,  false, false, "Regular",   40,  938, 28,  153.00, 86.0),
                    new Player(null, "Tim David",            "Batsman",      "Singapore",   1.0,  false, false, "Regular",   64, 1624,  0,  164.00, 87.5),
                    new Player(null, "Mitchell Marsh",       "All-rounder",  "Australia",   1.0,  false, false, "Regular",   58, 1392, 36,  142.00, 86.5),
                    new Player(null, "Spencer Johnson",      "Bowler",       "Australia",   0.75, false, false, "Regular",   22,   10, 28,   88.00, 83.0),
                    new Player(null, "Jake Fraser-McGurk",   "Batsman",      "Australia",   0.75, false, false, "Regular",   24,  764,  0,  183.00, 85.0),
                    new Player(null, "Adam Zampa",           "Bowler",       "Australia",   0.75, false, false, "Regular",   71,   16, 87,   88.00, 87.0),

                    // England
                    new Player(null, "Phil Salt",            "Wicketkeeper", "England",     1.0,  false, false, "Regular",   58, 1672,  0,  162.00, 87.0),
                    new Player(null, "Harry Brook",          "Batsman",      "England",     1.0,  false, false, "Regular",   36,  955,  0,  155.00, 86.0),
                    new Player(null, "Liam Livingstone",     "All-rounder",  "England",     1.0,  false, false, "Regular",   70, 1619, 28,  155.00, 87.0),
                    new Player(null, "Jofra Archer",         "Bowler",       "England",     1.5,  false, false, "Regular",   37,   88, 46,   95.00, 90.0),
                    new Player(null, "Sam Curran",           "All-rounder",  "England",     1.0,  false, false, "Regular",   77, 1204, 72,  142.00, 87.5),
                    new Player(null, "Mark Wood",            "Bowler",       "England",     1.0,  false, false, "Regular",   30,   24, 37,   92.00, 87.0),
                    new Player(null, "Moeen Ali",            "All-rounder",  "England",     0.75, false, false, "Regular",   88, 1396, 74,  139.00, 85.5),
                    new Player(null, "Will Jacks",           "All-rounder",  "England",     0.75, false, false, "Regular",   35,  898, 18,  163.00, 85.0),
                    new Player(null, "Jacob Bethell",        "All-rounder",  "England",     0.5,  false, false, "Regular",   18,  412,  8,  150.00, 82.0),

                    // South Africa
                    new Player(null, "Reeza Hendricks",      "Batsman",      "South Africa",0.75, false, false, "Regular",   63, 1842,  0,  137.00, 84.0),
                    new Player(null, "Ryan Rickelton",       "Wicketkeeper", "South Africa",0.5,  false, false, "Regular",   22,  618,  0,  148.00, 82.0),
                    new Player(null, "Tristan Stubbs",       "Batsman",      "South Africa",0.75, false, false, "Regular",   38,  876,  0,  157.00, 84.5),
                    new Player(null, "Gerald Coetzee",       "Bowler",       "South Africa",0.75, false, false, "Regular",   25,   18, 33,   90.00, 84.0),
                    new Player(null, "Lungi Ngidi",          "Bowler",       "South Africa",0.75, false, false, "Regular",   56,   24, 64,   85.00, 85.0),
                    new Player(null, "Ottneil Baartman",     "Bowler",       "South Africa",0.5,  false, false, "Regular",   18,    6, 23,   82.00, 81.5),
                    new Player(null, "Tabraiz Shamsi",       "Bowler",       "South Africa",0.75, false, false, "Regular",   44,   12, 53,   84.00, 85.5),
                    new Player(null, "Keshav Maharaj",       "Bowler",       "South Africa",0.5,  false, false, "Regular",   38,   34, 44,   81.00, 83.5),
                    new Player(null, "Aiden Markram",        "All-rounder",  "South Africa",1.0,  false, false, "Regular",   68, 1786, 22,  141.00, 87.0),

                    // West Indies
                    new Player(null, "Shimron Hetmyer",      "Batsman",      "West Indies", 0.75, false, false, "Regular",   82, 1889,  0,  153.00, 86.0),
                    new Player(null, "Alzarri Joseph",       "Bowler",       "West Indies", 1.0,  false, false, "Regular",   46,   22, 61,   88.00, 87.5),
                    new Player(null, "Romario Shepherd",     "All-rounder",  "West Indies", 0.75, false, false, "Regular",   47,  656, 52,  148.00, 85.5),
                    new Player(null, "Rovman Powell",        "Batsman",      "West Indies", 0.75, false, false, "Regular",   58, 1312,  8,  157.00, 84.5),
                    new Player(null, "Akeal Hosein",         "Bowler",       "West Indies", 0.5,  false, false, "Regular",   42,   89, 44,   95.00, 83.5),
                    new Player(null, "Jason Holder",         "All-rounder",  "West Indies", 0.75, false, false, "Regular",  100, 1246, 89,  122.00, 85.0),

                    // New Zealand
                    new Player(null, "Devon Conway",         "Wicketkeeper", "New Zealand", 1.0,  false, false, "Regular",   67, 1863,  0,  128.00, 87.0),
                    new Player(null, "Daryl Mitchell",       "All-rounder",  "New Zealand", 0.75, false, false, "Regular",   55, 1402, 14,  145.00, 85.0),
                    new Player(null, "Martin Guptill",       "Batsman",      "New Zealand", 0.5,  false, false, "Regular",  122, 3531,  0,  133.00, 82.0),
                    new Player(null, "Lockie Ferguson",      "Bowler",       "New Zealand", 1.0,  false, false, "Regular",   55,   20, 67,   91.00, 88.0),
                    new Player(null, "Kyle Jamieson",        "All-rounder",  "New Zealand", 0.75, false, false, "Regular",   27,  233, 30,  115.00, 84.0),
                    new Player(null, "Rachin Ravindra",      "All-rounder",  "New Zealand", 0.75, false, false, "Regular",   32,  924, 12,  138.00, 84.5),
                    new Player(null, "Matt Henry",           "Bowler",       "New Zealand", 0.5,  false, false, "Regular",   30,   14, 36,   83.00, 82.5),
                    new Player(null, "Michael Bracewell",    "All-rounder",  "New Zealand", 0.5,  false, false, "Regular",   30,  672, 18,  143.00, 82.0),

                    // Sri Lanka
                    new Player(null, "Wanindu Hasaranga",    "All-rounder",  "Sri Lanka",   1.0,  false, false, "Regular",   76,  788, 93,  133.00, 89.5),
                    new Player(null, "Pathum Nissanka",      "Batsman",      "Sri Lanka",   0.5,  false, false, "Regular",   50, 1423,  0,  135.00, 83.5),
                    new Player(null, "Matheesha Pathirana",  "Bowler",       "Sri Lanka",   1.0,  false, false, "Regular",   42,   12, 56,   90.00, 88.0),
                    new Player(null, "Kusal Mendis",         "Wicketkeeper", "Sri Lanka",   0.75, false, false, "Regular",   82, 2187,  0,  141.00, 85.0),
                    new Player(null, "Maheesh Theekshana",   "Bowler",       "Sri Lanka",   0.75, false, false, "Regular",   52,   18, 65,   87.00, 86.5),
                    new Player(null, "Dhananjaya de Silva",  "All-rounder",  "Sri Lanka",   0.5,  false, false, "Regular",   64,  982, 38,  126.00, 83.0),

                    // Bangladesh
                    new Player(null, "Shakib Al Hasan",      "All-rounder",  "Bangladesh",  0.75, false, false, "Regular",  118, 2321,142,  122.00, 86.0),
                    new Player(null, "Mustafizur Rahman",    "Bowler",       "Bangladesh",  0.75, false, false, "Regular",   97,   38,126,   85.00, 86.5),
                    new Player(null, "Litton Das",           "Wicketkeeper", "Bangladesh",  0.5,  false, false, "Regular",   90, 2043,  0,  130.00, 83.0),
                    new Player(null, "Towhid Hridoy",        "Batsman",      "Bangladesh",  0.5,  false, false, "Regular",   36,  878,  3,  138.00, 81.5),

                    // Zimbabwe / Ireland / USA / Scotland (emerging talent)
                    new Player(null, "Sikandar Raza",        "All-rounder",  "Zimbabwe",    0.5,  false, false, "Regular",   98, 2178, 64,  148.00, 85.5),
                    new Player(null, "Ryan Burl",             "All-rounder",  "Zimbabwe",    0.5,  false, false, "Regular",   54,  891, 38,  140.00, 82.5),
                    new Player(null, "Lorcan Tucker",        "Wicketkeeper", "Ireland",     0.5,  false, false, "Regular",   62, 1486,  0,  132.00, 81.0),

                    // ─── UNCAPPED PLAYERS ──────────────────────────────────────────────────────

                    new Player(null, "Aryan Juyal",          "Wicketkeeper", "India",       0.2,  false, false, "Uncapped",  18,  342,  0,  148.00, 76.0),
                    new Player(null, "Naman Dhir",           "All-rounder",  "India",       0.2,  false, false, "Uncapped",  22,  498,  6,  152.00, 76.5),
                    new Player(null, "Shams Mulani",         "All-rounder",  "India",       0.2,  false, false, "Uncapped",  24,  312, 18,  128.00, 75.0),
                    new Player(null, "Ricky Bhui",           "Batsman",      "India",       0.2,  false, false, "Uncapped",  40,  986,  0,  134.00, 74.0),
                    new Player(null, "Samarth Naik",         "Batsman",      "India",       0.2,  false, false, "Uncapped",  14,  352,  0,  141.00, 73.5),
                    new Player(null, "Ayush Badoni",         "Batsman",      "India",       0.2,  false, false, "Uncapped",  35,  712,  4,  143.00, 77.0),
                    new Player(null, "Nehal Wadhera",        "Batsman",      "India",       0.2,  false, false, "Uncapped",  26,  602,  0,  147.00, 75.5),
                    new Player(null, "Donovan Ferreira",     "All-rounder",  "South Africa",0.2,  false, false, "Uncapped",  20,  458,  8,  152.00, 74.5),
                    new Player(null, "Kwena Maphaka",        "Bowler",       "South Africa",0.2,  false, false, "Uncapped",  12,    4, 17,   82.00, 74.0),
                    new Player(null, "Dewald Brevis",        "Batsman",      "South Africa",0.3,  false, false, "Uncapped",  30,  786,  2,  162.00, 78.0),
                    new Player(null, "Noor Ahmad",           "Bowler",       "Afghanistan", 0.3,  false, false, "Uncapped",  38,   12, 47,   88.00, 79.5),
                    new Player(null, "Fazalhaq Farooqi",     "Bowler",       "Afghanistan", 0.5,  false, false, "Uncapped",  52,   18, 64,   87.00, 82.0),
                    new Player(null, "Ibrahim Zadran",       "Batsman",      "Afghanistan", 0.3,  false, false, "Uncapped",  44, 1124,  0,  132.00, 78.5),
                    new Player(null, "Azmatullah Omarzai",   "All-rounder",  "Afghanistan", 0.3,  false, false, "Uncapped",  32,  524, 24,  138.00, 78.0),
                    new Player(null, "Mujeeb Ur Rahman",     "Bowler",       "Afghanistan", 0.5,  false, false, "Uncapped",  63,   14, 78,   85.00, 83.0),
                    new Player(null, "Finn Allen",           "Batsman",      "New Zealand", 0.3,  false, false, "Uncapped",  36,  994,  0,  172.00, 79.0),
                    new Player(null, "Zak Crawley",          "Batsman",      "England",     0.2,  false, false, "Uncapped",  12,  298,  0,  143.00, 73.0),
                    new Player(null, "Brydon Carse",         "All-rounder",  "England",     0.3,  false, false, "Uncapped",  24,  312, 22,  138.00, 77.0),
                    new Player(null, "Nuwan Thushara",       "Bowler",       "Sri Lanka",   0.3,  false, false, "Uncapped",  28,    8, 36,   85.00, 77.5),
                    new Player(null, "Matthew Short",        "All-rounder",  "Australia",   0.3,  false, false, "Uncapped",  28,  712,  8,  155.00, 77.0),
                    new Player(null, "Padikkal Devdutt",     "Batsman",      "India",       0.3,  false, false, "Uncapped",  52, 1248,  0,  133.00, 79.0),
                    new Player(null, "Sai Sudharsan",        "Batsman",      "India",       0.5,  false, false, "Uncapped",  38, 1092,  0,  140.00, 81.5),
                    new Player(null, "Harshit Rana",         "Bowler",       "India",       0.5,  false, false, "Uncapped",  28,   14, 35,   86.00, 81.0),
                    new Player(null, "Yash Dayal",           "Bowler",       "India",       0.4,  false, false, "Uncapped",  32,   10, 38,   84.00, 79.5),
                    new Player(null, "Kumar Kushagra",       "Wicketkeeper", "India",       0.2,  false, false, "Uncapped",  12,  268,  0,  142.00, 73.0),
                    new Player(null, "Sachin Baby",          "All-rounder",  "India",       0.2,  false, false, "Uncapped",  60,  892, 24,  136.00, 73.5),
                    new Player(null, "Digvijay Deshmukh",    "Batsman",      "India",       0.2,  false, false, "Uncapped",  16,  368,  0,  138.00, 73.0),
                    new Player(null, "Prayas Ray Barman",    "Bowler",       "India",       0.2,  false, false, "Uncapped",  18,    6, 22,   82.00, 72.5),
                    new Player(null, "Suyash Sharma",        "Bowler",       "India",       0.2,  false, false, "Uncapped",  22,    8, 26,   83.00, 73.0),
                    new Player(null, "Vyshak Vijaykumar",    "Bowler",       "India",       0.2,  false, false, "Uncapped",  24,   12, 28,   84.00, 73.5),
                    new Player(null, "Rasikh Salam",         "Bowler",       "India",       0.2,  false, false, "Uncapped",  20,    6, 24,   83.00, 73.0),

                    // ─── ADDITIONAL 100 PLAYERS ────────────────────────────────────────────────

                    // India – Batsmen
                    new Player(null, "Mayank Agarwal",       "Batsman",      "India",       0.75, false, false, "Regular",   96, 2971,  0,  141.00, 85.0),
                    new Player(null, "Manish Pandey",        "Batsman",      "India",       0.5,  false, false, "Regular",  170, 3673,  0,  125.00, 82.0),
                    new Player(null, "Ambati Rayudu",        "Batsman",      "India",       0.5,  false, false, "Regular",  188, 4351,  0,  124.00, 81.5),
                    new Player(null, "Robin Uthappa",        "Wicketkeeper", "India",       0.5,  false, false, "Regular",  205, 4952,  0,  130.00, 80.5),
                    new Player(null, "Wriddhiman Saha",      "Wicketkeeper", "India",       0.5,  false, false, "Regular",  194, 3103,  0,  126.00, 80.0),
                    new Player(null, "Naman Ojha",           "Wicketkeeper", "India",       0.2,  false, false, "Regular",   92, 1937,  0,  122.00, 78.0),
                    new Player(null, "Karun Nair",           "Batsman",      "India",       0.4,  false, false, "Regular",   75, 1581,  0,  128.00, 80.0),
                    new Player(null, "Arun Jaitley",         "Batsman",      "India",       0.2,  false, false, "Uncapped",  14,  286,  0,  136.00, 71.0),
                    new Player(null, "Himanshu Rana",        "Batsman",      "India",       0.2,  false, false, "Uncapped",  18,  412,  0,  133.00, 71.5),
                    new Player(null, "Anmolpreet Singh",     "Batsman",      "India",       0.2,  false, false, "Uncapped",  22,  534,  0,  137.00, 72.0),
                    new Player(null, "Arpit Vasavada",       "Batsman",      "India",       0.2,  false, false, "Uncapped",  26,  668,  2,  130.00, 72.5),
                    new Player(null, "Rajat Patidar",        "Batsman",      "India",       0.5,  false, false, "Regular",   46, 1124,  0,  148.00, 83.0),
                    new Player(null, "Sarfaraz Khan",        "Batsman",      "India",       0.5,  false, false, "Regular",   48,  984,  0,  144.00, 82.5),
                    new Player(null, "B Sai Sudharsan",      "Batsman",      "India",       0.3,  false, false, "Uncapped",  26,  632,  0,  138.00, 78.5),

                    // India – All-rounders
                    new Player(null, "Krunal Pandya",        "All-rounder",  "India",       0.75, false, false, "Regular",  107, 1741, 67,  132.00, 85.0),
                    new Player(null, "Deepak Hooda",         "All-rounder",  "India",       0.5,  false, false, "Regular",   89, 1757, 26,  140.00, 83.0),
                    new Player(null, "Vijay Shankar",        "All-rounder",  "India",       0.4,  false, false, "Regular",   61,  981, 28,  128.00, 80.5),
                    new Player(null, "Rahul Tewatia",        "All-rounder",  "India",       0.5,  false, false, "Regular",   82, 1166, 50,  149.00, 83.5),
                    new Player(null, "Shivam Mavi",          "Bowler",       "India",       0.4,  false, false, "Regular",   56,   28, 64,   86.00, 81.5),
                    new Player(null, "Chetan Sakariya",      "Bowler",       "India",       0.3,  false, false, "Regular",   38,   12, 43,   83.00, 79.5),
                    new Player(null, "Harshal Patel",        "Bowler",       "India",       0.75, false, false, "Regular",   98,  188,135,   92.00, 87.0),
                    new Player(null, "Siddharth Kaul",       "Bowler",       "India",       0.3,  false, false, "Regular",   68,   18, 72,   82.00, 79.0),
                    new Player(null, "Basil Thampi",         "Bowler",       "India",       0.2,  false, false, "Regular",   38,    8, 41,   83.00, 78.0),
                    new Player(null, "Piyush Chawla",        "Bowler",       "India",       0.3,  false, false, "Regular",  189,   58,247,   80.00, 82.0),
                    new Player(null, "Harbhajan Singh",      "Bowler",       "India",       0.2,  false, false, "Regular",  163,   27,150,   82.00, 79.5),
                    new Player(null, "Pragyan Ojha",         "Bowler",       "India",       0.2,  false, false, "Regular",   84,   12, 89,   78.00, 77.0),
                    new Player(null, "Jayant Yadav",         "All-rounder",  "India",       0.3,  false, false, "Regular",   68,  478, 46,  122.00, 79.5),
                    new Player(null, "R Sai Kishore",        "Bowler",       "India",       0.3,  false, false, "Uncapped",  32,    8, 38,   81.00, 78.0),
                    new Player(null, "Tanvir Sangha",        "Bowler",       "India",       0.2,  false, false, "Uncapped",  16,    4, 18,   82.00, 72.0),
                    new Player(null, "Mohit Sharma",         "Bowler",       "India",       0.3,  false, false, "Regular",  108,   28,132,   82.00, 80.5),
                    new Player(null, "Saurabh Tiwary",       "Batsman",      "India",       0.2,  false, false, "Regular",   89, 1584,  0,  118.00, 77.5),
                    new Player(null, "Ankit Rajpoot",        "Bowler",       "India",       0.2,  false, false, "Regular",   50,   10, 55,   83.00, 77.5),
                    new Player(null, "Rahul Sharma",         "Bowler",       "India",       0.2,  false, false, "Regular",   72,   18, 76,   80.00, 77.0),
                    new Player(null, "Kulwant Khejroliya",   "Bowler",       "India",       0.2,  false, false, "Uncapped",  24,    6, 28,   81.00, 71.5),
                    new Player(null, "Baba Aparajith",       "All-rounder",  "India",       0.2,  false, false, "Uncapped",  36,  622, 14,  126.00, 72.5),
                    new Player(null, "Abhimanyu Easwaran",   "Batsman",      "India",       0.2,  false, false, "Uncapped",  20,  488,  0,  130.00, 72.0),

                    // Australia – additional
                    new Player(null, "Aaron Finch",          "Batsman",      "Australia",   0.75, false, false, "Regular",  103, 3122,  0,  139.00, 83.5),
                    new Player(null, "D'Arcy Short",         "All-rounder",  "Australia",   0.3,  false, false, "Regular",   46,  858, 12,  142.00, 79.0),
                    new Player(null, "Ben McDermott",        "Wicketkeeper", "Australia",   0.3,  false, false, "Regular",   38,  876,  0,  140.00, 79.5),
                    new Player(null, "Nathan Ellis",         "Bowler",       "Australia",   0.5,  false, false, "Regular",   36,   10, 47,   87.00, 82.0),
                    new Player(null, "Xavier Bartlett",      "Bowler",       "Australia",   0.4,  false, false, "Regular",   24,    8, 30,   86.00, 80.5),
                    new Player(null, "Cooper Connolly",      "All-rounder",  "Australia",   0.3,  false, false, "Uncapped",  18,  378,  8,  144.00, 77.0),
                    new Player(null, "Josh Inglis",          "Wicketkeeper", "Australia",   0.5,  false, false, "Regular",   44, 1024,  0,  152.00, 83.0),
                    new Player(null, "Matthew Kuhnemann",    "Bowler",       "Australia",   0.3,  false, false, "Regular",   22,    8, 26,   82.00, 78.5),
                    new Player(null, "Sean Abbott",          "Bowler",       "Australia",   0.3,  false, false, "Regular",   26,   12, 32,   84.00, 79.0),

                    // England – additional
                    new Player(null, "Dawid Malan",          "Batsman",      "England",     0.5,  false, false, "Regular",   68, 1876,  0,  132.00, 83.0),
                    new Player(null, "Jason Roy",            "Batsman",      "England",     0.75, false, false, "Regular",  105, 3196,  0,  145.00, 84.5),
                    new Player(null, "Alex Hales",           "Batsman",      "England",     0.5,  false, false, "Regular",   76, 2214,  0,  148.00, 83.5),
                    new Player(null, "Chris Jordan",         "Bowler",       "England",     0.5,  false, false, "Regular",   94,  226, 93,  128.00, 84.0),
                    new Player(null, "Reece Topley",         "Bowler",       "England",     0.5,  false, false, "Regular",   36,    8, 44,   84.00, 82.0),
                    new Player(null, "Tom Curran",           "All-rounder",  "England",     0.4,  false, false, "Regular",   48,  356, 42,  136.00, 80.5),
                    new Player(null, "Tom Hartley",          "Bowler",       "England",     0.3,  false, false, "Uncapped",  20,    6, 24,   81.00, 77.5),
                    new Player(null, "Jordan Cox",           "Wicketkeeper", "England",     0.3,  false, false, "Uncapped",  16,  368,  0,  143.00, 77.0),
                    new Player(null, "Adil Rashid",          "Bowler",       "England",     0.5,  false, false, "Regular",   98,  246, 98,   92.00, 85.0),

                    // South Africa – additional
                    new Player(null, "Rassie van der Dussen","Batsman",      "South Africa",0.75, false, false, "Regular",   68, 1642,  6,  131.00, 84.0),
                    new Player(null, "Temba Bavuma",         "Batsman",      "South Africa",0.5,  false, false, "Regular",   81, 1867,  2,  119.00, 82.0),
                    new Player(null, "Wayne Parnell",        "All-rounder",  "South Africa",0.3,  false, false, "Regular",   96,  824, 78,  127.00, 80.0),
                    new Player(null, "Patrick Kruger",       "Bowler",       "South Africa",0.2,  false, false, "Uncapped",  14,    4, 18,   81.00, 72.0),
                    new Player(null, "Lizaad Williams",      "Bowler",       "South Africa",0.3,  false, false, "Regular",   28,    8, 33,   84.00, 79.0),
                    new Player(null, "Wiaan Mulder",         "All-rounder",  "South Africa",0.5,  false, false, "Regular",   38,  612, 32,  126.00, 82.0),
                    new Player(null, "Tony de Zorzi",        "Batsman",      "South Africa",0.4,  false, false, "Regular",   32,  834,  0,  136.00, 80.5),
                    new Player(null, "Ryan van Tonder",      "Batsman",      "South Africa",0.2,  false, false, "Uncapped",  20,  468,  2,  138.00, 73.0),

                    // West Indies – additional
                    new Player(null, "Brandon King",         "Batsman",      "West Indies", 0.5,  false, false, "Regular",   58, 1442,  0,  141.00, 83.0),
                    new Player(null, "Kyle Mayers",          "All-rounder",  "West Indies", 0.5,  false, false, "Regular",   52,  984, 22,  142.00, 83.5),
                    new Player(null, "Shai Hope",            "Wicketkeeper", "West Indies", 0.5,  false, false, "Regular",  112, 2886,  0,  116.00, 82.0),
                    new Player(null, "Keacy Carty",          "Batsman",      "West Indies", 0.2,  false, false, "Uncapped",  24,  556,  0,  132.00, 73.0),
                    new Player(null, "Obed McCoy",           "Bowler",       "West Indies", 0.4,  false, false, "Regular",   42,   12, 52,   85.00, 81.0),
                    new Player(null, "Gudakesh Motie",       "Bowler",       "West Indies", 0.3,  false, false, "Regular",   36,   14, 42,   83.00, 79.5),
                    new Player(null, "Hayden Walsh Jr",      "Bowler",       "West Indies", 0.3,  false, false, "Regular",   44,   18, 50,   88.00, 80.0),
                    new Player(null, "Shamarh Brooks",       "Batsman",      "West Indies", 0.3,  false, false, "Regular",   38,  876,  0,  124.00, 79.0),

                    // New Zealand – additional
                    new Player(null, "Glenn Phillips",       "Batsman",      "New Zealand", 0.75, false, false, "Regular",   68, 1678,  8,  156.00, 85.5),
                    new Player(null, "Mark Chapman",         "Batsman",      "New Zealand", 0.3,  false, false, "Regular",   40,  868,  2,  135.00, 79.5),
                    new Player(null, "Henry Nicholls",       "Batsman",      "New Zealand", 0.3,  false, false, "Regular",   26,  624,  0,  118.00, 78.5),
                    new Player(null, "Tim Southee",          "Bowler",       "New Zealand", 0.5,  false, false, "Regular",  112,  278,148,   92.00, 83.5),
                    new Player(null, "Blair Tickner",        "Bowler",       "New Zealand", 0.3,  false, false, "Regular",   22,    6, 27,   82.00, 78.0),
                    new Player(null, "Ben Sears",            "Bowler",       "New Zealand", 0.3,  false, false, "Uncapped",  14,    4, 17,   88.00, 77.0),
                    new Player(null, "Mark Watt",            "Bowler",       "New Zealand", 0.2,  false, false, "Uncapped",  18,    6, 20,   82.00, 72.0),

                    // Sri Lanka – additional
                    new Player(null, "Charith Asalanka",     "Batsman",      "Sri Lanka",   0.5,  false, false, "Regular",   56, 1312,  4,  138.00, 83.0),
                    new Player(null, "Dasun Shanaka",        "All-rounder",  "Sri Lanka",   0.5,  false, false, "Regular",   86, 1478, 52,  148.00, 83.5),
                    new Player(null, "Ashen Bandara",        "Batsman",      "Sri Lanka",   0.2,  false, false, "Uncapped",  18,  412,  0,  131.00, 72.0),
                    new Player(null, "Dunith Wellalage",     "All-rounder",  "Sri Lanka",   0.3,  false, false, "Uncapped",  28,  338, 28,  122.00, 78.0),
                    new Player(null, "Binura Fernando",      "Bowler",       "Sri Lanka",   0.3,  false, false, "Regular",   26,    8, 30,   85.00, 78.5),
                    new Player(null, "Jeffrey Vandersay",    "Bowler",       "Sri Lanka",   0.3,  false, false, "Regular",   46,   18, 52,   84.00, 79.0),
                    new Player(null, "Dilshan Madushanka",   "Bowler",       "Sri Lanka",   0.4,  false, false, "Regular",   32,   10, 40,   87.00, 81.0),

                    // Afghanistan – additional
                    new Player(null, "Mohammad Nabi",        "All-rounder",  "Afghanistan", 0.75, false, false, "Regular",  104, 1687, 93,  136.00, 85.5),
                    new Player(null, "Gulbadin Naib",        "All-rounder",  "Afghanistan", 0.3,  false, false, "Regular",   68,  762, 48,  124.00, 79.0),
                    new Player(null, "Rahmanullah Gurbaz",   "Wicketkeeper", "Afghanistan", 0.5,  false, false, "Regular",   54, 1578,  0,  148.00, 83.5),
                    new Player(null, "Najibullah Zadran",    "Batsman",      "Afghanistan", 0.4,  false, false, "Regular",   78, 1624,  8,  162.00, 82.0),
                    new Player(null, "Karim Janat",          "All-rounder",  "Afghanistan", 0.2,  false, false, "Uncapped",  32,  524, 18,  134.00, 73.0),

                    // Bangladesh – additional
                    new Player(null, "Mahmudullah",          "All-rounder",  "Bangladesh",  0.3,  false, false, "Regular",  120, 2264, 42,  126.00, 80.0),
                    new Player(null, "Mehidy Hasan Miraz",   "All-rounder",  "Bangladesh",  0.5,  false, false, "Regular",   82,  786, 74,  112.00, 82.0),
                    new Player(null, "Taskin Ahmed",         "Bowler",       "Bangladesh",  0.5,  false, false, "Regular",   72,   24, 84,   88.00, 83.0),
                    new Player(null, "Rishad Hossain",       "Bowler",       "Bangladesh",  0.3,  false, false, "Uncapped",  26,   14, 32,   90.00, 78.0),
                    new Player(null, "Soumya Sarkar",        "All-rounder",  "Bangladesh",  0.2,  false, false, "Regular",   84, 1468, 24,  129.00, 78.5),
                    new Player(null, "Tanzid Hasan",         "Batsman",      "Bangladesh",  0.2,  false, false, "Uncapped",  22,  548,  0,  144.00, 73.0),

                    // Scotland / Netherlands / UAE / Oman (associate nations with T20 pedigree)
                    new Player(null, "Matthew Cross",        "Wicketkeeper", "Scotland",    0.2,  false, false, "Uncapped",  52, 1124,  0,  122.00, 71.5),
                    new Player(null, "George Munsey",        "Batsman",      "Scotland",    0.2,  false, false, "Uncapped",  58, 1312,  0,  146.00, 72.5),
                    new Player(null, "Max O'Dowd",           "Batsman",      "Netherlands", 0.2,  false, false, "Uncapped",  48, 1068,  0,  128.00, 72.0),
                    new Player(null, "Bas de Leede",         "All-rounder",  "Netherlands", 0.3,  false, false, "Uncapped",  52,  712, 38,  136.00, 77.5),
                    new Player(null, "Logan van Beek",       "All-rounder",  "Netherlands", 0.2,  false, false, "Uncapped",  40,  388, 34,  128.00, 72.0),
                    new Player(null, "Vikramjit Singh",      "Batsman",      "Netherlands", 0.2,  false, false, "Uncapped",  36,  824,  2,  140.00, 73.0),
                    new Player(null, "Roelof van der Merwe", "All-rounder",  "Netherlands", 0.2,  false, false, "Regular",   78,  734, 68,  128.00, 78.5),

                    // USA / Canada (emerging T20 nations)
                    new Player(null, "Monank Patel",         "Wicketkeeper", "USA",         0.2,  false, false, "Uncapped",  38,  876,  0,  132.00, 72.0),
                    new Player(null, "Aaron Jones",          "Batsman",      "USA",         0.2,  false, false, "Uncapped",  44,  968,  8,  148.00, 73.5),
                    new Player(null, "Saurabh Netravalkar",  "Bowler",       "USA",         0.2,  false, false, "Uncapped",  40,   12, 48,   84.00, 72.5),
                    new Player(null, "Steven Taylor",        "Batsman",      "USA",         0.2,  false, false, "Uncapped",  46,  986,  4,  136.00, 72.0),
                    new Player(null, "Nosthush Kenjige",     "Bowler",       "USA",         0.2,  false, false, "Uncapped",  28,    8, 32,   83.00, 71.5),
                    new Player(null, "Navneet Dhaliwal",     "Batsman",      "Canada",      0.2,  false, false, "Uncapped",  24,  524,  0,  138.00, 71.0),

                    // Ireland – additional
                    new Player(null, "Paul Stirling",        "Batsman",      "Ireland",     0.3,  false, false, "Regular",  128, 3124,  4,  138.00, 80.0),
                    new Player(null, "Andrew Balbirnie",     "Batsman",      "Ireland",     0.2,  false, false, "Regular",  106, 2312,  0,  122.00, 78.0),
                    new Player(null, "Mark Adair",           "All-rounder",  "Ireland",     0.2,  false, false, "Regular",   72,  624, 52,  128.00, 78.5),
                    new Player(null, "Curtis Campher",       "All-rounder",  "Ireland",     0.2,  false, false, "Regular",   56,  686, 36,  132.00, 78.0),
                    new Player(null, "Gareth Delany",        "All-rounder",  "Ireland",     0.2,  false, false, "Regular",   48,  748, 22,  148.00, 77.5)
            ));
        }
    }
}