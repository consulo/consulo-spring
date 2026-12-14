/*
 * Copyright (c) 2000-2007 JetBrains s.r.o. All Rights Reserved.
 */
package com.intellij.spring.security.model.xml.converters;

import com.intellij.spring.model.xml.DomSpringBean;
import com.intellij.spring.model.xml.beans.ConstructorArg;
import com.intellij.spring.security.constants.SpringSecurityClassesConstants;
import com.intellij.spring.security.references.SpringSecurityRolePsiReferenceProvider;
import com.intellij.util.xml.*;

public class SecurityRoleConstructorArgConverter extends Converter<Object> implements CustomReferenceConverter {
    public Object fromString(@Nullable @NonNls String s, ConvertContext context) {
        return s;
    }

    public String toString(@Nullable Object o, ConvertContext context) {
        return null;
    }

    @NotNull
    public PsiReference[] createReferences(GenericDomValue genericDomValue, PsiElement element, ConvertContext context) {
        String stringValue = genericDomValue.getStringValue();
        return SpringSecurityRolePsiReferenceProvider.getSecurityRolesReferences(element, stringValue);
    }

    public static class SecurityRoleConstructorArgCondition implements Predicate<Pair<PsiType, GenericDomValue>> {
        public boolean test(Pair<PsiType, GenericDomValue> pair) {
            GenericDomValue genericDomValue = pair.getSecond();
            ConstructorArg arg = DomUtil.getParentOfType(genericDomValue, ConstructorArg.class, false);
            if (arg != null) {
                DomSpringBean springBean = DomUtil.getParentOfType(arg, DomSpringBean.class, false);
                if (springBean != null) {
                    PsiClass psiClass = springBean.getBeanClass();
                    return psiClass != null && SpringSecurityClassesConstants.GRANTED_AUTHORITY.equals(psiClass.getQualifiedName());
                }
            }
            return false;
        }
    }
}