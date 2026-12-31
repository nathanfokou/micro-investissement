package com.microinvest.common;

public sealed interface Outcome<T> {
  T value();

  record Created<T>(T value) implements Outcome<T> {}

  record AlreadyExists<T>(T value) implements Outcome<T> {}
}
