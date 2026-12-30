#!/bin/sh
set -e
for v in 1.21.1 1.21.4 1.21.5 1.21.6 1.21.11; do gradle build -Pmc=$v; done
