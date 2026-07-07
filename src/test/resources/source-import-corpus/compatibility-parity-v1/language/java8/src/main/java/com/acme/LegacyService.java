package com.acme;
interface LegacyPort { String load(); }
public class LegacyService implements LegacyPort { public String load() { return "ok"; } }
