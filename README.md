# Blossom E-commerce

[![CI](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/fraybaotalora/blossom-ecommerce/actions/workflows/ci.yml)
[![Quality gate](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=alert_status)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=fraybaotalora_blossom-ecommerce&metric=coverage)](https://sonarcloud.io/summary/overall?id=fraybaotalora_blossom-ecommerce)

Full-stack e-commerce application for managing products, users and orders.

## Continuous integration

GitHub Actions runs on every pull request to `main` and after every merge:

1. Builds the backend and runs the unit and integration tests. The build fails below 80% line coverage.
2. Sends the results to SonarQube Cloud, which reports coverage, bugs and duplicated code on the pull request.

The analysis needs a `SONAR_TOKEN` repository secret. Without it, that step is skipped.
