/*
 * Copyright (c) 2000-2007 JetBrains s.r.o. All Rights Reserved.
 */
package com.intellij.aop.psi;

import com.intellij.java.language.impl.psi.impl.PsiElementFactoryImpl;
import com.intellij.java.language.psi.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.ast.ASTNode;
import consulo.util.lang.Comparing;

import jakarta.annotation.Nonnull;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;

/**
 * @author peter
 */
public class PsiArgsExpression extends AopElementBase implements PsiPointcutExpression {
    private static final TypeArgumentMatcher ARGS_MATCHER = new TypeArgumentMatcher() {
        @Override
        public PointcutMatchDegree apply(PsiType actualType, AopReferenceTarget target) {
            if (super.apply(actualType, target) == PointcutMatchDegree.TRUE || target.isAssignableFrom(actualType)) {
                return PointcutMatchDegree.TRUE;
            }

            String typeText = target.getQualifiedName();
            PsiPrimitiveType primitiveType = PsiElementFactoryImpl.getPrimitiveType(typeText);
            if (primitiveType != null && !(actualType instanceof PsiPrimitiveType)) {
                if (primitiveType == PsiPrimitiveType.getUnboxedType(actualType)) {
                    return PointcutMatchDegree.TRUE;
                }
            }
            else if (actualType instanceof PsiPrimitiveType actualPrimitiveType) {
                return PointcutMatchDegree.valueOf(Comparing.equal(actualPrimitiveType.getBoxedTypeName(), typeText)
                    || CommonClassNames.JAVA_LANG_NUMBER.equals(typeText)
                    || CommonClassNames.JAVA_LANG_OBJECT.equals(typeText));
            }
            return PointcutMatchDegree.FALSE;
        }
    };

    public PsiArgsExpression(@Nonnull ASTNode node) {
        super(node);
    }

    @Override
    public String toString() {
        return "PsiArgsExpression";
    }

    @RequiredReadAction
    public @Nullable AopParameterList getParameterList() {
        return findChildByClass(AopParameterList.class);
    }

    @Nonnull
    @Override
    @RequiredReadAction
    public PointcutMatchDegree acceptsSubject(PointcutContext context, PsiMember member) {
        if (member instanceof PsiMethod method) {
            AopParameterList parameterList = getParameterList();
            return parameterList != null
                ? parameterList.matches(context, method.getParameterList(), ARGS_MATCHER)
                : PointcutMatchDegree.FALSE;
        }
        return PointcutMatchDegree.FALSE;
    }

    @Nonnull
    @Override
    public Collection<AopPsiTypePattern> getPatterns() {
        return Arrays.asList(AopPsiTypePattern.TRUE);
    }
}