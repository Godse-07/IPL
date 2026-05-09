package com.ipl.auction.controller.ws;

import com.ipl.auction.dto.BidMessage;
import com.ipl.auction.service.AuctionEngineService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class AuctionWSController {

    private final AuctionEngineService auctionEngineService;

    @MessageMapping("/room.bid")
    public void handleBid(@Payload BidMessage bidMessage, Principal principal) {
        if (bidMessage.getUsername() == null && principal != null) {
            bidMessage.setUsername(principal.getName());
        }
        auctionEngineService.processBid(bidMessage);
    }
}
