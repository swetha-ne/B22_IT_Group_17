#!/bin/sh
set -eu
cp /checkout/pom.xml /work/pom.xml
cp -R /checkout/src /work/src
exec mvn -B test "-Dcucumber.filter.tags=$CUCUMBER_FILTER_TAGS" -DargLine=-Xmx384m
