package com.algalyst.audit;

/** P03 preserves lifecycle metadata only. No caller-supplied personal content enters history. */
public final class SafeSnapshot {
  private final String json;

  private SafeSnapshot(String json) {
    this.json = json;
  }

  public static SafeSnapshot redacted() {
    return new SafeSnapshot("{\"redacted\":true}");
  }

  public static SafeSnapshot lifecycle(long version, boolean archived) {
    if (version < 0) {
      throw new IllegalArgumentException("Invalid version");
    }
    return new SafeSnapshot(
        "{\"redacted\":true,\"version\":" + version + ",\"archived\":" + archived + "}");
  }

  String json() {
    return json;
  }
}
