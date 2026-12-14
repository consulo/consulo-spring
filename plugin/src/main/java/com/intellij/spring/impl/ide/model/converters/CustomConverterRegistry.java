package com.intellij.spring.impl.ide.model.converters;

import consulo.util.lang.Pair;
import consulo.xml.dom.Converter;
import consulo.xml.dom.GenericDomValue;
import jakarta.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

public class CustomConverterRegistry {
  private final Map<Class, Pair<Predicate<GenericDomValue>, Converter>> myCustomConverters = new HashMap<>();

  public void registryConverter(Class aClass, Pair<Predicate<GenericDomValue>, Converter> pair) {
    myCustomConverters.put(aClass, pair);
  }

  @Nullable
  public Converter getCustomConverter(Class aClass, GenericDomValue context) {
    Pair<Predicate<GenericDomValue>, Converter> pair = myCustomConverters.get(aClass);
    if (pair != null && pair.first.test(context)) {
      return pair.second;
    }
    return null;
  }
}
