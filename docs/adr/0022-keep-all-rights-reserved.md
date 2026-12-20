# 0022. Keep all rights reserved

Date: 2026-12-20
Status: accepted

## Context
The repository is about to become public. A public repository needs a license decision,
because without one nobody knows what they may do. The project is a portfolio piece, and a
separate commercial version may follow. Other repositories of the same author already use
different licenses (some open, some reserved), so the choice here is made for this project.

## Decision
The code is published to be read and evaluated. All rights are reserved: no permission to
copy, modify, distribute or use it without written permission. The text is the same as in
the author's other reserved repository. Outside contributions are not accepted.

Why:
- The main goal is to be read by people who hire. Reading needs no license.
- A commercial version is possible. An open license (MIT, Apache 2.0) gives the base away to
  anyone, including a competitor. Reserved rights keep that road free.
- The author is the only copyright holder. Accepting outside contributions would make a later
  change of license hard, because each author would have to agree.
- A license applies to the versions already published. A closed version can be opened later
  (for example with Apache 2.0). An open version cannot be closed again for the copies that
  already exist.

## Alternatives
- MIT or Apache 2.0: the usual choice for Java showcases and it invites use. It gives away the
  base of a possible product, so it was not chosen.
- AGPL-3.0: stops closed competitors who offer the service on a network, but many companies
  avoid it, which is bad for a portfolio.
- PolyForm Noncommercial: lets people run it for non-commercial use, but it is less known and
  it is not open source in the strict sense.

## Consequences
- Anyone can read the code and fork it inside GitHub (the GitHub terms allow this), but nobody
  may run or reuse it. GitHub shows the license as "Other".
- Nobody can try the application from the repository. The README and the tests show how it works.
- Pull requests from outside are closed without review. The README says so.
- If the author wants more reach later, the license can change for new versions. It is a new
  record that replaces this one.
- Third-party dependencies keep their own licenses. They are used as libraries and are not
  copied into the repository.
