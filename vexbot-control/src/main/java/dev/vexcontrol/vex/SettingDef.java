package dev.vexcontrol.vex;

/** One VexBot gameplay setting (from SettingsCli in VexBot 3.2.34). kind: bool | number | percent | text. */
public record SettingDef(String key, String kind, String desc) {}
