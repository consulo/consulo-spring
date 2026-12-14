/*
 * Copyright (c) 2000-2007 JetBrains s.r.o. All Rights Reserved.
 */
package com.intellij.aop.jam;

import com.intellij.aop.*;
import com.intellij.aop.psi.AllAdvisedElementsSearcher;
import com.intellij.java.language.psi.*;
import com.intellij.testFramework.IdeaTestUtil;
import com.intellij.testFramework.PsiTestUtil;
import com.intellij.testFramework.fixtures.JavaCodeInsightFixtureTestCase;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.access.RequiredWriteAction;
import consulo.application.Result;
import consulo.component.extension.Extensions;
import consulo.language.editor.WriteCommandAction;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.virtualFileSystem.VirtualFile;
import consulo.virtualFileSystem.util.VirtualFileUtil;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * @author peter
 */
public class AopModelTest extends JavaCodeInsightFixtureTestCase {
  private VirtualFile myRoot;
  private AopModelImpl myModel;

  @RequiredUIAccess
  protected void setUp() throws Exception {
    super.setUp();
    myRoot = myFixture.getTempDirFixture().getFile("");
    new WriteCommandAction(getProject()) {
      @Override
      @RequiredWriteAction
      protected void run(Result result) throws Throwable {
        PsiTestUtil.addSourceRoot(myModule, myRoot);
      }
    }.execute();
    AopLiteFixture.addAopAnnotations(myFixture);
    myModel = AopModuleService.getService(myModule).getModel();
  }

  public void testGetAspects() throws Throwable {
    PsiJavaFile psiFile = createFile( "@" + AopConstants.ASPECT_ANNO + "\nclass FooAspect {}\n" +
                                            "@" + AopConstants.ASPECT_ANNO + "\nclass BarAspect {}");
    PsiClass fooAspectClass = psiFile.getClasses()[0];
    PsiClass barAspectClass = psiFile.getClasses()[1];

    assertUnorderedCollection(
      myModel.getAspects(),
      (Consumer<AopAspect>) aopAspect -> assertEquals(fooAspectClass, aopAspect.getPsiClass()),
      (Consumer<AopAspect>) aopAspect -> assertEquals(barAspectClass, aopAspect.getPsiClass())
    );
  }

  @RequiredUIAccess
  public void testGetPointcuts() throws Throwable {
    PsiJavaFile psiFile = createFile( "@" + AopConstants.ASPECT_ANNO + "\nclass FooAspect {" +
                                            "@" + AopConstants.POINTCUT_ANNO + " void foo() {} }\n" +

                                            "@" + AopConstants.ASPECT_ANNO + "\nclass BarAspect {" +
                                            "@" + AopConstants.POINTCUT_ANNO + " void bar() {} } " +

                                            "class NotAspect {" +
                                            "@" + AopConstants.POINTCUT_ANNO + " void foo() {} }");

    PsiClass fooAspectClass = psiFile.getClasses()[0];
    PsiClass barAspectClass = psiFile.getClasses()[1];
    PsiClass notAspectClass = psiFile.getClasses()[2];

    List<AopPointcutImpl> list = myModel.getPointcuts();
    assertUnorderedCollection(
      list,
      (Consumer<AopPointcut>) aopPointcut -> {
        assertEquals(fooAspectClass.getMethods()[0], ((AopPointcutImpl) aopPointcut).getPsiElement());
        assertEquals("FooAspect.foo", aopPointcut.getQualifiedName().getValue());
      },
      (Consumer<AopPointcut>) aopPointcut -> {
        assertEquals(barAspectClass.getMethods()[0], ((AopPointcutImpl) aopPointcut).getPsiElement());
        assertEquals("BarAspect.bar", aopPointcut.getQualifiedName().getValue());
      },
      (Consumer<AopPointcut>) aopPointcut -> {
        assertEquals(notAspectClass.getMethods()[0], ((AopPointcutImpl) aopPointcut).getPsiElement());
        assertEquals("NotAspect.foo", aopPointcut.getQualifiedName().getValue());
      }
    );
  }

  @RequiredUIAccess
  public void testGetAdvices() throws Throwable {
    PsiJavaFile psiFile = createFile( "@" + AopConstants.ASPECT_ANNO + "\nclass FooAspect {" +
                                            "@" + AopConstants.BEFORE_ANNO + " void before() {} \n" +
                                            "@" + AopConstants.AFTER_ANNO + " void after() {} \n" +
                                            "@" + AopConstants.AFTER_RETURNING_ANNO + " void afterReturning() {} \n" +
                                            "@" + AopConstants.AFTER_THROWING_ANNO + " void afterThrowing() {} \n" +
                                            "@" + AopConstants.AROUND_ANNO + "(\"execution\") void around() {} \n" +
                                            "}");

    PsiClass fooAspectClass = psiFile.getClasses()[0];
    List<? extends AopAdvice> advices = myModel.getAspects().get(0).getAdvices();

    Consumer<AopAdvice>[] checkers = new Consumer[5];
    for (int i = 0; i < checkers.length; i++) {
      int i1 = i;
      checkers[i] = aopAdvice -> {
        assertEquals(fooAspectClass.getMethods()[i1], ((AopAdviceImpl) aopAdvice).getPsiElement());
        AopAdviceType adviceType = aopAdvice.getAdviceType();
        assertEquals(AopAdviceType.values()[i1], adviceType);
        if (adviceType == AopAdviceType.AFTER_RETURNING) assertInstanceOf(aopAdvice, AopAfterReturningAdviceImpl.class);
        else if (adviceType == AopAdviceType.AFTER_THROWING) assertInstanceOf(aopAdvice, AopAfterThrowingAdviceImpl.class);
      };
    }

    assertUnorderedCollection(advices, checkers);
  }

  @RequiredUIAccess
  public void testGetIntroductions() throws Throwable {
    IdeaTestUtil.registerExtension(Extensions.getRootArea(), AopProvider.EXTENSION_POINT_NAME, new AopProvider() {
      @Nullable
      public AopAdvisedElementsSearcher getAdvisedElementsSearcher(@Nonnull PsiClass aClass) {
        return new AllAdvisedElementsSearcher(getPsiManager());
      }
    }, getTestRootDisposable());

    PsiJavaFile psiFile = createFile("@" + AopConstants.ASPECT_ANNO + "\nclass FooAspect {" +
                                           "@" + AopConstants.DECLARE_PARENTS_ANNO + "(value=\"aaa.bbb.*+\",defaultImpl=\"java.lang.String\") Object before; \n" +
                                           "}");

    PsiClass fooAspectClass = psiFile.getClasses()[0];
    AopAspectImpl aspect = myModel.getAspects().get(0);
    assertUnorderedCollection(aspect.getIntroductions(),
        (Consumer<AopIntroduction>) aopIntroduction -> {
      assertEquals(fooAspectClass.getFields()[0], ((AopIntroductionImpl)aopIntroduction).getPsiElement());
      assertEquals("aaa.bbb.*+", aopIntroduction.getTypesMatching().getStringValue());
      assertEquals("aaa.bbb.*+", aopIntroduction.getTypesMatching().getValue().getText());
      assertEquals(CommonClassNames.JAVA_LANG_STRING, aopIntroduction.getDefaultImpl().getStringValue());
      assertEquals(getJavaFacade().findClass(CommonClassNames.JAVA_LANG_STRING), aopIntroduction.getDefaultImpl().getValue());
      assertEquals(CommonClassNames.JAVA_LANG_OBJECT, aopIntroduction.getImplementInterface().getStringValue());
      assertEquals(getJavaFacade().findClass(CommonClassNames.JAVA_LANG_OBJECT), aopIntroduction.getImplementInterface().getValue());
    });
  }

  private JavaPsiFacade getJavaFacade() {
    return JavaPsiFacade.getInstance(getProject());
  }

  @RequiredUIAccess
  private PsiJavaFile createFile(final String text) {
    VirtualFile file = new WriteCommandAction<VirtualFile>(getProject()) {
      @Override
      @RequiredWriteAction
      protected void run(Result<VirtualFile> result) throws Throwable {
        VirtualFile file = myRoot.createChildData(this, "Aspects.java");

        VirtualFileUtil.saveText(file, text);
        result.setResult(file);
      }
    }.execute().getResultObject();

    return (PsiJavaFile)getPsiManager().findFile(file);
  }

  public void testPointcutExpression() throws Throwable {
    final PsiMethod method = getJavaFacade().getElementFactory()
      .createMethodFromText("@" + AopConstants.POINTCUT_ANNO + "(\"xxx\")\n" + "void foo(int a) {}", null);
    AopPointcut pointcut = new AopPointcutImpl() {
      @Nonnull
      @Override
      public PsiMethod getPsiElement() {
        return method;
      }
    };
    assertEquals("xxx", pointcut.getExpression().getStringValue());
  }

  @RequiredReadAction
  public void testPointcutExpressionInPointcutAttribute() throws Throwable {
    IdeaTestUtil.registerExtension(Extensions.getRootArea(), AopProvider.EXTENSION_POINT_NAME, new AopProvider() {
      @Override
      public AopAdvisedElementsSearcher getAdvisedElementsSearcher(@Nonnull final PsiClass aClass) {
        return new AopAdvisedElementsSearcher(aClass.getManager()) {
          @Override
          public boolean test(Predicate<PsiClass> processor) {
            throw new UnsupportedOperationException("Method doProcess is not yet implemented in " + getClass().getName());
          }
        };
      }
    }, getTestRootDisposable());

    final PsiMethod method = myFixture.addClass("class Foo { " +
                                                "@" + AopConstants.AFTER_RETURNING_ANNO + "(pointcut=\"xxx\")\n" + "void foo(int a) {}" +
                                                "}").getMethods()[0];
    AopAfterReturningAdviceImpl advice = new AopAfterReturningAdviceImpl() {
      @Override
      public PsiMethod getPsiElement() {
        return method;
      }
    };
    assertEquals("xxx", advice.getPointcutExpression().getText());
  }
}
