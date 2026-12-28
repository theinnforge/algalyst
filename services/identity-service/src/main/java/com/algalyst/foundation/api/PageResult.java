package com.algalyst.foundation.api;

import java.util.List;

public record PageResult<T>(List<T> items, int page, int size, long total) {
  public PageResult {
    new PageRequest(page, size);
    items = List.copyOf(items);
    if (total < 0 || items.size() > size || items.size() > total) {
      throw new IllegalArgumentException("Invalid page result");
    }
  }
}
