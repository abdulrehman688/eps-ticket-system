# EPS Project — Simple Student Guide (for Viva)

This is a quick, plain-English guide to understand and explain the project.

---

## 1. What is this project?

An **Operating System CPU Scheduling Simulator**.
It implements **EPS — Enhanced Priority Scheduling**, which is:

> **Preemptive Priority Scheduling + Aging**

Each support **ticket is treated as a process**. The app shows how the CPU
(an agent) picks which process to run next.

---

## 2. The OS idea (one line each)

| OS term | In this project |
|---|---|
| Process | Ticket |
| CPU | Support agent |
| Ready queue | Tier queue (Tier1–Tier4) |
| Priority | Comes from severity |
| Starvation | A low-priority ticket never getting served |
| Aging | Slowly raising a waiting ticket's priority |

**Priority rule:** *lower number = higher priority.*
`CRITICAL = 1`, `HIGH = 2`, `MEDIUM = 3`, `LOW = 4`.

---

## 3. How the algorithm works

1. Every process has: **Arrival Time (AT)**, **Burst Time (BT)** and a **Priority**.
2. At each time unit, the CPU runs the **arrived process with the best
   (smallest) priority number**.
3. **Preemptive:** if a higher-priority process arrives, it **interrupts**
   the running one. The interrupted one saves its remaining time and resumes later.
4. **Aging (the enhancement):** every few time units a process waits, its
   priority number is reduced by 1 (gets more important):

   ```
   effectivePriority = effectivePriority − 1   (cannot go below 1)
   ```

   This guarantees a low-priority process eventually rises to the top and runs —
   so **no process starves**.

**Tie-break order:** Priority → smaller remaining burst → earlier arrival.

---

## 4. The formulas (memorize these)

```
Starting Time (ST)   = the time the process FIRST starts running
Waiting Time (WT)    = ST − AT
Turnaround Time (TAT)= WT + BT
Completion Time (CT) = ST + BT

Average WT  = (sum of all WT) / number of processes
Average TAT = (sum of all TAT) / number of processes
```

Other metrics shown:
- **CPU Utilization** = busy time ÷ total time × 100
- **Throughput** = processes ÷ total time
- **Context Switches** = how many times the CPU switched process
- **Response Time** = ST − AT (time until first run)
- **Starvation Count** = processes that waited too long

---

## 5. Worked example (the built-in sample data)

7 urgent **HIGH** tickets keep arriving, and one **LOW** ticket (#6 Abdul Rehman)
keeps getting pushed back.

- **Without aging:** ticket #6 would wait until everything else finished (WT = 14) → **starvation**.
- **With aging (this project):** #6's priority rises (4 → 3 → 2) and it runs much earlier (WT = 6).

Result (you can show this in the app):

| Metric | With Aging (EPS) | Without Aging |
|---|---|---|
| Average Waiting Time | **1.25** | 1.75 |
| Average Turnaround | **3.13** | 3.63 |
| Starvation Count | **0** | (ticket #6 starves) |

**Conclusion:** aging lowered the average waiting/turnaround time **and** removed starvation.

---

## 6. How to run

**Backend (Java + Spring Boot):**
```
cd backend
mvn spring-boot:run
```
Runs at `http://localhost:8080`.

**Frontend (just HTML/JS):**
Open `frontend/index.html` with VS Code **Live Server**.

---

## 7. What each part does

- **`scheduler/EPSEngine.java`** — the actual algorithm (the most important file).
- **`scheduler/TierQueueManager.java`** — groups processes into the 4 tiers.
- **`service/TicketService.java`** — create / run / resolve a ticket.
- **`service/MetricsService.java`** — calculates the average metrics.
- **`model/Ticket.java`** — the process (PID, AT, BT, priority, ST, CT, WT, TAT, RT).
- **`controller/`** — the web API the frontend calls.
- **`frontend/`** — the web pages (dashboard, queues, ticket detail, etc.).
- **`backend/data/*.json`** — stores the tickets/settings (used instead of a database).

---

## 8. Likely viva questions & short answers

**Q: What scheduling algorithm did you implement?**
Preemptive Priority Scheduling with Aging (we call it EPS).

**Q: Why preemptive?**
Because a more urgent process should be able to interrupt a less urgent one
immediately, instead of waiting for it to finish.

**Q: What problem does priority scheduling have, and how did you solve it?**
**Starvation** — low-priority processes may never run. We solved it with
**aging**: a waiting process slowly gains priority until it runs.

**Q: Lower number means higher or lower priority?**
Lower number = higher priority (1 is the most important).

**Q: How is Waiting Time calculated?**
WT = Starting Time − Arrival Time.

**Q: What is a context switch?**
When the CPU stops one process and starts another.

**Q: Where is the algorithm in the code?**
In `EPSEngine.java`, method `run(...)` — it simulates time unit by unit.

**Q: How do you prove aging helps?**
The Analytics page compares the same processes **with aging vs without aging** —
with aging, average waiting time and starvation are lower.
