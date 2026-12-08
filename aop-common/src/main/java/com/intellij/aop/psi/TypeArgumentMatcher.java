/*
 * Copyright (c) 2000-2007 JetBrains s.r.o. All Rights Reserved.
 */
package com.intellij.aop.psi;

import com.intellij.java.language.psi.PsiType;

import java.util.function.BiFunction;

/**
 * @author peter
 */
public class TypeArgumentMatcher implements BiFunction<PsiType, AopReferenceTarget, PointcutMatchDegree> {
    public static final TypeArgumentMatcher NO_AUTOBOXING = new TypeArgumentMatcher();

    protected TypeArgumentMatcher() {
    }

    @Override
    public PointcutMatchDegree apply(PsiType actualType, AopReferenceTarget holder) {
        return holder.accepts(actualType);
    }
}
