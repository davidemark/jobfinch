# 0010. Keep skill profiles in files, behind an interface

Date: 2026-12-17
Status: accepted

## Context
Postings are scored against the skills of each user. The first version has a few
users and no accounts. Profiles are personal data and must never be committed.

## Decision
One YAML file per user, in a folder outside version control set by PROFILES_DIR.
The file name is the user id. The matching module reads profiles through an
interface that takes a user id, so the source can change.

## Alternatives
- A database table edited through an API: needed for many users, but it adds an
  API, accounts and migrations before the scoring is proven.
- One shared file with all the users: simpler, but it mixes personal data and
  makes it easy to leak one user's profile with another's.

## Consequences
- Profiles are simple to read and to edit by hand, and stay out of the repository.
- The user id is part of every call and every stored score from the start, so
  moving to a database later does not change the scoring code.
- At that point the files are imported once and no longer used.
- Profiles are not backed up by the application.
