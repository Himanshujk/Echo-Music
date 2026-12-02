# Release the Android app. Run `make help`.
BUMP ?= patch

.PHONY: help release

help:
	@echo "make release  bump the version, push main, build, sign and PUBLISH the release"
	@echo ""
	@echo "Options: BUMP=patch|minor|major (default patch)  YES=1 (no question)"
	@echo "Needs a clean main in sync with origin and the signing key (see scripts/release-local.sh)."

release:
	scripts/release.sh $(BUMP) $(if $(YES),--yes)
