# 0011. Score postings with weighted keywords

Date: 2026-12-17
Status: accepted
Updated: 2026-12-18 (reasons added, the decision is unchanged)

## Context
Each posting needs a score for each user, with a reason the user can understand
and correct. The first version must be simple to explain and to test.

## Decision
The score is the sum of the weights (1 to 5) of the skills found as whole words in
the title and description, case-insensitive. A skill in the title counts double
and each skill counts once. Negative terms subtract their weight. Only the words
written in the profile (aliases) are searched. A posting at or above the user's
threshold is reported, together with the matched terms.

Why these rules:
- Whole words only, so "Java" does not match "JavaScript".
- A skill in the title counts double: the title says what the job is, while a
  description often lists many nice-to-have skills.
- Each skill counts once, so a long description that repeats a word does not get a
  higher score for it.
- Only the aliases written in the profile are searched: nothing is guessed, so every
  point can be explained.
- Weights from 1 to 5 are enough to tell "nice to have" from "must have" without
  looking more precise than the method is.
- The threshold is per profile, because users differ in how many postings they want.

## Alternatives
- Embeddings and similarity: understands synonyms and other languages, but is
  hard to explain and to tune. It can be added later and compared with this
  method.
- A language model that reads each posting: flexible, slow and costly, and not
  repeatable.

## Consequences
- Every score can be explained line by line and tested.
- Synonyms and other languages are missed unless they are listed as aliases.
- Weights and threshold can be tuned in the profile without changing the code;
  changing the rules needs a new record that supersedes this one.
