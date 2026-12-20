# 0021. Scale limits and what would change

Date: 2026-12-20
Status: accepted

## Context
The application is built for one person, or a few, on one small computer. This record says
what would break if many people used it on a cluster (for example Kubernetes), and whether
Kafka and Redis would then be needed. It is written down so nobody has to guess, and so the
choices of 0001 and 0020 are not mistaken for a claim that the project needs them today.

## What holds today
- One running copy of the application, with its database, Kafka and a mail server.
- A few users with a profile file each, and a few sources with a few dozen postings a day.
- Tested with a real feed, a real Kafka and a real PostgreSQL (0007, 0020).

## What would break first, in this order
1. **More than one copy of the application.** The download and the digest are scheduled
   inside the application (0013, 0017). With two copies, each one would download every feed and
   send every digest, so users would get duplicate emails and sources would get duplicate
   requests.
   Why it matters first: it breaks as soon as a second copy runs, before any load problem.
   What would change: a shared lock for the scheduled jobs (for example ShedLock on PostgreSQL,
   which needs no Redis), or moving the jobs out of the application, for example into a
   Kubernetes CronJob.
2. **The scores table.** The matching module stores one row for every posting and every user,
   also for the ones that are not reported (0011). With 10,000 users and 5,000 postings a day
   that is 50 million rows a day. PostgreSQL would be the limit long before any message broker.
   What would change: store only the matches above the threshold, or find the users interested
   in a posting by its terms, instead of checking every user.
3. **Profiles in files.** One file per user (0010) does not work for thousands of users, and
   they could not edit them. What would change: profiles in the database and a way to edit
   them. 0010 put them behind an interface, so the rest of the code does not change.
4. **Sending the email.** One mail server at home would not do. What would change: a mail
   service with its own limits, reputation and unsubscribe links.

## Would Kafka and Redis be needed?
- **Kafka: probably useful, not the only choice.** With many copies of the application,
  postings must be shared out so each one is handled once. Kafka does this with consumer
  groups, and it keeps the events so a new consumer can read them again (0020). A queue in
  PostgreSQL (`SKIP LOCKED`) or RabbitMQ could do the sharing too. Kafka is worth its cost when
  there are several consumers and a need to read events again.
  Why not decided as "needed": at a few thousand postings a day, throughput is not a problem
  for any of these.
- **Redis: optional.** It would help with a limit on requests per site that is shared by all
  copies, and with a cache if a web interface had many readers. Everything else (the list of
  postings already seen, the locks, the queue) PostgreSQL already does. For the list of seen
  postings, a database constraint is also safer than a cache.
- **Kubernetes: useful only after point 1.** It runs many copies, which is exactly what the
  application cannot do safely yet.

## Decision
Do not change the design now. The project stays a single-copy application, and its
documentation says so. The points above are the plan if it ever needs to grow.
Why: building for a scale nobody has asked for would cost time and add parts that fail. It is
better to know the limits and where the next change would go.

## Alternatives
- Build for many copies from the start: more work now, with no user that needs it.
- Say nothing about the limits: simpler, but a reader could think the application is ready for
  a cluster. It is not.

## Consequences
- The README has a "Limits" section that links here, and the planned list no longer promises
  Redis for the wrong reasons.
- If Redis is added, it needs its own record with a real use, such as a request limit per site
  shared by all copies, and an honest note that it is also a learning goal.
- Point 1 is a real bug for a deployment with two copies. A note in the README says to run one.
