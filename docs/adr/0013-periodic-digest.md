# 0013. Send one digest email per user, on a schedule

Date: 2026-12-18
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
A user wants to hear about the postings that fit, without being flooded. Sending
an email can fail, and failures must not lose postings.

## Decision
A scheduled job (daily by default, configurable) sends each user one email with
the postings scored at or above their threshold since the previous digest, in order
of score, each with its link and the reasons for the score. Nothing is sent when
there is nothing new. An entry is marked as sent only after the mail server has
accepted the message.

Why daily: postings are published slowly and a person reads them once a day, so a more
frequent email would only add noise. Why 08:00: it is only a default, a time when the
email is read in the morning; the time and the time zone are configurable.

## Alternatives
- One email per posting: immediate, but noisy, with many sends to retry.
- A digest plus an immediate email for very high scores: useful, and can be added
  later on top of this.

## Consequences
- One message per user per run, easy to retry as a whole.
- A good posting can wait until the next run.
- A crash between sending and marking can send an entry twice, which is accepted.
- The job needs a schedule and a time zone, and a single running instance.
- In development emails go to a fake mail server; real credentials come from the
  environment and never from the repository.
