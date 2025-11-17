GRADLE ?= ./gradlew

.PHONY: spotbugs spotbugs-main spotbugs-test clean

spotbugs-main:
	$(GRADLE) spotbugsMain

spotbugs-test:
	$(GRADLE) spotbugsTest

spotbugs: spotbugs-main spotbugs-test

clean:
	$(GRADLE) clean
