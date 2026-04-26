SHELL := /bin/zsh

SDK_ROOT ?= /Users/matsuotakumi/Library/Android/sdk
ADB := $(SDK_ROOT)/platform-tools/adb
EMULATOR := $(SDK_ROOT)/emulator/emulator
AVD ?= Pixel_9_Pro_XL
GRADLE_USER_HOME := $(PWD)/.gradle-home
TMPDIR_LOCAL := $(PWD)/.tmp
GRADLE := GRADLE_USER_HOME=$(GRADLE_USER_HOME) ./gradlew -Djava.io.tmpdir=$(TMPDIR_LOCAL)

.PHONY: prep emulator devices install install-app install-demo run-app run-demo run

prep:
	mkdir -p $(TMPDIR_LOCAL) $(GRADLE_USER_HOME)

emulator:
	$(EMULATOR) -avd $(AVD) -gpu swiftshader_indirect

devices:
	$(ADB) devices

install: prep
	$(GRADLE) :app:installDebug :demo:installDebug

install-app: prep
	$(GRADLE) :app:installDebug

install-demo: prep
	$(GRADLE) :demo:installDebug

run-app:
	$(ADB) shell am start -n com.example.notifyfilter/.ui.MainActivity

run-demo:
	$(ADB) shell am start -n com.example.notifyfilter.demo/.NotificationSenderActivity

run: run-app run-demo
