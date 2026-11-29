package com.carbonx.trading.domain.exchange;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure price-time matching engine (OOP-4: only decides fills; it never touches DB or remote
 * services). Makers are sorted by best price first, then oldest first; same-company orders are
 * skipped. The taker's own state is not mutated — the application service applies fills.
 */
@Component
public final class PriceTimeMatchingEngine {

    public List<TradeProposal> match(ExchangeOrder taker, List<ExchangeOrder> makers) {
        if (taker == null || makers == null || makers.isEmpty()) {
            return List.of();
        }
        List<ExchangeOrder> ranked = makers.stream()
                .filter(taker::canMatchWith)
                .sorted(makerComparator(taker.side()))
                .toList();

        List<TradeProposal> fills = new ArrayList<>();
        long remaining = taker.remainingQuantity();
        for (ExchangeOrder maker : ranked) {
            if (remaining <= 0) {
                break;
            }
            long qty = Math.min(remaining, maker.remainingQuantity());
            long buyId = taker.side() == ExchangeSide.BUY ? taker.id() : maker.id();
            long sellId = taker.side() == ExchangeSide.SELL ? taker.id() : maker.id();
            fills.add(new TradeProposal(buyId, sellId, maker.price(), qty, taker.side()));
            remaining -= qty;
        }
        return List.copyOf(fills);
    }

    private static Comparator<ExchangeOrder> makerComparator(ExchangeSide takerSide) {
        Comparator<ExchangeOrder> byPrice = Comparator.comparing(ExchangeOrder::price);
        Comparator<ExchangeOrder> bestPrice = takerSide == ExchangeSide.BUY
                ? byPrice
                : byPrice.reversed();
        return bestPrice.thenComparing(ExchangeOrder::createdAt);
    }
}
