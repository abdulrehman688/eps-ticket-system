package com.ehps.controller;

import com.ehps.dto.QueueSnapshot;
import com.ehps.model.Settings;
import com.ehps.model.Ticket;
import com.ehps.repository.SettingsRepository;
import com.ehps.scheduler.TierQueueManager;
import com.ehps.service.TicketService;
import com.ehps.utils.SeverityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * QueueController - Exposes the 4-tier queue snapshots for the
 * Queue Visualization page.
 *
 *  GET /api/queues
 */
@RestController
@RequestMapping("/api/queues")
public class QueueController {

    private final TicketService ticketService;
    private final SettingsRepository settingsRepository;

    public QueueController(TicketService ticketService, SettingsRepository settingsRepository) {
        this.ticketService = ticketService;
        this.settingsRepository = settingsRepository;
    }

    @GetMapping
    public ResponseEntity<List<QueueSnapshot>> getQueues() {
        List<Ticket> allTickets = ticketService.getAllTickets();
        TierQueueManager manager = ticketService.getQueueManager();
        manager.calculatePriority(allTickets);

        Map<String, List<Ticket>> sorted = manager.sort(allTickets);
        Settings settings = settingsRepository.get();

        List<QueueSnapshot> snapshots = new ArrayList<>();
        for (String tier : TierQueueManager.TIER_ORDER) {
            long target = switch (tier) {
                case "Tier1" -> settings.getTargetTier1();
                case "Tier2" -> settings.getTargetTier2();
                case "Tier3" -> settings.getTargetTier3();
                default -> settings.getTargetTier4();
            };
            snapshots.add(new QueueSnapshot(
                    tier,
                    SeverityUtils.tierLabel(tier),
                    target,
                    sorted.getOrDefault(tier, new ArrayList<>())
            ));
        }

        return ResponseEntity.ok(snapshots);
    }
}
