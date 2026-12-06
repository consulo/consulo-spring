package com.intellij.spring.impl.ide.model.structure;

import com.intellij.spring.impl.ide.model.xml.DomSpringBean;
import com.intellij.spring.impl.ide.model.xml.beans.Beans;
import consulo.codeEditor.Editor;
import consulo.disposer.Disposable;
import consulo.fileEditor.structureView.StructureViewTreeElement;
import consulo.fileEditor.structureView.tree.Sorter;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.xml.ide.structureView.impl.xml.XmlStructureViewTreeModel;
import consulo.xml.language.psi.XmlFile;
import consulo.xml.language.psi.XmlTag;
import consulo.xml.dom.DomElement;
import consulo.xml.dom.DomElementNavigationProvider;
import consulo.xml.dom.DomElementsNavigationManager;
import consulo.xml.dom.DomManager;

import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

public class SpringStructureViewModel extends XmlStructureViewTreeModel implements Disposable
{

  private final SpringModelTreeElement myRoot;

  public SpringStructureViewModel(@Nonnull XmlFile xmlFile, @Nullable Editor editor) {
     this(xmlFile, editor, DomElementsNavigationManager.getManager(xmlFile.getProject()).getDomElementsNavigateProvider(DomElementsNavigationManager.DEFAULT_PROVIDER_NAME),
          false);
  }

  public SpringStructureViewModel(@Nonnull XmlFile xmlFile, @Nullable Editor editor, DomElementNavigationProvider navigationProvider, boolean showBeanStructure) {

    super(xmlFile, editor);
    myRoot = new SpringModelTreeElement(getPsiFile(), navigationProvider, showBeanStructure);
  }

  @Nonnull
  public StructureViewTreeElement getRoot() {
    return myRoot;
  }

  @Nonnull
  public Sorter[] getSorters() {
     return new Sorter[]{Sorter.ALPHA_SORTER};
  }

  /**
   * The tree has the beans of the file, so what is inside of a bean is shown by the bean.
   */
  @Override
  public Object getCurrentEditorElement() {
    Object element = super.getCurrentEditorElement();
    if (element instanceof PsiElement) {
      PsiElement psiElement = (PsiElement)element;
      DomManager domManager = DomManager.getDomManager(psiElement.getProject());
      XmlTag tag = PsiTreeUtil.getParentOfType(psiElement, XmlTag.class, false);
      while (tag != null) {
        DomElement domElement = domManager.getDomElement(tag);
        DomSpringBean springBean = domElement == null ? null : domElement.getParentOfType(DomSpringBean.class, false);
        if (springBean != null && springBean.getParent() instanceof Beans) {
          return springBean.getXmlElement();
        }
        tag = PsiTreeUtil.getParentOfType(tag, XmlTag.class, true);
      }
    }
    return element;
  }
}
