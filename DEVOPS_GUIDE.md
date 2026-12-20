# DevOps guide

This repository contains six business services, a Spring Cloud Gateway, and
an Eureka Discovery server. The local Compose stack starts each business
service with its own PostgreSQL database, plus persistent storage for identity
signing keys and intervention photos. The local branch plan is main for
releases and develop for integration.

## Review and commit the feature

Start on feature/devops-docker-cicd and inspect the working tree:

~~~bash
git status --short --branch
git branch -avv
git diff
git diff --cached
~~~

This checkout already has application changes staged and unstaged. The
Users-Service source and Maven files must be committed for CI to build. A normal
git commit includes every staged file. Keep the staged IDE file and unrelated
root POM edits out of the commit, while keeping the Users-Service changes:

~~~bash
git restore --staged .idea/encodings.xml
git add Users-Service .github/workflows/ci-cd.yml compose.yaml DEVOPS_GUIDE.md
git diff --cached --stat
git diff --cached
~~~

Review the staged diff. It should include the service source, Docker setup,
workflow, and guide. It should exclude .idea and the root pom.xml changes.
Then commit:

~~~bash
git commit -m "Add Users-Service Docker and CI/CD"
git log --oneline --graph --decorate -10
~~~

## Push and use the branches

The branches exist locally. Publish develop first, then the feature branch:

~~~bash
git switch develop
git push -u origin develop

git switch feature/devops-docker-cicd
git push -u origin feature/devops-docker-cicd
~~~

Open a pull request from feature/devops-docker-cicd into develop. After CI
passes and the change is reviewed, merge it. Open a second pull request from
develop into main. The merge into main publishes the image to GHCR.

## Git command reference

~~~bash
git clone REPOSITORY_URL                 # Download a repository
git remote -v                             # Show configured remotes
git config --global user.name "Your Name" # Set commit author name
git config --global user.email "you@example.com"
git fetch origin                          # Download remote refs without merging
git pull --ff-only                        # Update current branch safely
git status                                # See staged and unstaged changes
git add PATH                              # Stage selected changes
git diff                                  # Review unstaged changes
git diff --cached                         # Review staged changes
git commit -m "message"                   # Record staged changes
git log --oneline --graph --decorate      # Inspect history
git show COMMIT                           # Inspect one commit
git branch -avv                           # List local and remote branches
git switch BRANCH                         # Switch branches
git switch -c NEW_BRANCH                  # Create and switch to a branch
git push -u origin BRANCH                  # Push and set its upstream
git merge --no-ff BRANCH                  # Merge with a merge commit
git stash push -u -m "work in progress"   # Save tracked and untracked work
git stash list                             # List saved stashes
git stash pop                              # Reapply the newest stash
git cherry-pick COMMIT                    # Apply one commit to this branch
git tag -a v0.1.0 -m "Release 0.1.0"       # Create a release tag
git push origin v0.1.0                     # Push a release tag
git revert COMMIT                          # Undo with a new commit
git restore PATH                           # Discard unstaged edits to a path
git reset --soft HEAD~1                    # Undo last commit, keep changes staged
~~~

git restore discards edits to the selected path. git reset --hard and
git clean -fd can permanently discard work; inspect git status first and avoid
them while you have changes you want to keep.

For a merge conflict, edit the marked files, stage resolutions with git add
PATH, then run git merge --continue. Use git merge --abort to cancel. During a
rebase, use git rebase --continue or git rebase --abort.

## Build and run the local stack

Install and start Docker Desktop first. From the repository root, build and
start the database, Discovery, Gateway, and all six business services:

~~~bash
docker compose up --build -d
docker compose ps
docker compose logs -f intervention-service
~~~

The gateway listens on port 9999, the Eureka dashboard on 8761, and PostgreSQL
on 5432. Requests to business services go through the gateway. Stop containers
while keeping named volumes:

~~~bash
docker compose down
~~~

Each service has a Dockerfile. For example, build and run Users-Service alone:

~~~bash
docker build -t users-service:local Users-Service
docker run --name users-service -p 8080:8080 users-service:local
docker ps
docker logs -f users-service
docker stop users-service
docker rm users-service
docker image ls
docker image inspect users-service:local
~~~

The Compose configuration uses separate PostgreSQL databases for the six
services. H2 remains the default when a service is run directly with Maven.
Override the local database password by setting `POSTGRES_PASSWORD` before
starting Compose.

## CI/CD flow

GitHub Actions runs Maven verification and builds all service images for pull
requests and pushes to main or develop. A push to main or a
v* tag also publishes each image to GitHub Container Registry (GHCR), under a
service-specific package name. The workflow grants GITHUB_TOKEN packages:
write permission only to the publish job.
