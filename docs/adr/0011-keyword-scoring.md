# 0011. Score postings with weighted keywords

Date: 2026-12-17
Status: accepted

## Context
Each posting needs a score for each user, with a reason the user can understand
and correct. The first version must be simple to explain and to test.

## Decision
The score is the sum of the weights (1 to 5) of the skills found as whole words in
the title and description, case-insensitive. A skill in the title counts double
and each skill counts once. Negative terms subtract their weight. Only the words
written in the profile (aliases) are searched. A posting at or above the user's
threshold is reported, together with the matched terms.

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
