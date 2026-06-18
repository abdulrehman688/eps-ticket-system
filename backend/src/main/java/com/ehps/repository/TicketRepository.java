package com.ehps.repository;

import com.ehps.model.Ticket;
import com.ehps.storage.JsonFileStore;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * TicketRepository - Handles persistence of Ticket entities to tickets.json
 */
@Repository
public class TicketRepository {

    private static final String FILE_NAME = "tickets.json";
    private final JsonFileStore store;
    private final AtomicLong idCounter = new AtomicLong(0);

    public TicketRepository(JsonFileStore store) {
        this.store = store;
        initIdCounter();
    }

    private void initIdCounter() {
        List<Ticket> tickets = findAll();
        long max = 0;
        for (Ticket t : tickets) {
            if (t.getId() > max) max = t.getId();
        }
        idCounter.set(max);
    }

    public List<Ticket> findAll() {
        return store.readList(FILE_NAME, Ticket.class);
    }

    public Optional<Ticket> findById(long id) {
        return findAll().stream().filter(t -> t.getId() == id).findFirst();
    }

    public long nextId() {
        return idCounter.incrementAndGet();
    }

    public Ticket save(Ticket ticket) {
        List<Ticket> all = findAll();
        boolean updated = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == ticket.getId()) {
                all.set(i, ticket);
                updated = true;
                break;
            }
        }
        if (!updated) {
            all.add(ticket);
        }
        store.writeList(FILE_NAME, all);
        return ticket;
    }

    public void saveAll(List<Ticket> tickets) {
        store.writeList(FILE_NAME, tickets);
    }
}
