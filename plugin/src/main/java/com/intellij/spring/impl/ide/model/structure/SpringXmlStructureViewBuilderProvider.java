package com.intellij.spring.impl.ide.model.structure;

import com.intellij.spring.impl.ide.SpringManager;
import com.intellij.spring.impl.ide.SpringModel;
import consulo.codeEditor.Editor;
import consulo.fileEditor.structureView.StructureViewBuilder;
import consulo.fileEditor.structureView.StructureViewModel;
import consulo.fileEditor.structureView.TreeBasedStructureViewBuilder;
import consulo.fileEditor.structureView.tree.Sorter;
import consulo.xml.ide.structureView.xml.XmlStructureViewBuilderProvider;
import consulo.xml.language.psi.XmlFile;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

//@ExtensionImpl disabled - the view was never checked
public class SpringXmlStructureViewBuilderProvider implements XmlStructureViewBuilderProvider {
  @Nullable
  public StructureViewBuilder createStructureViewBuilder(@Nonnull final XmlFile file) {
    SpringManager springManager = SpringManager.getInstance(file.getProject());
    if (springManager.isSpringBeans(file)) {
      SpringModel localSpringModel = springManager.getLocalSpringModel(file);
      if (localSpringModel != null) {
        return new TreeBasedStructureViewBuilder() {
          @Nonnull
          @Override
          public StructureViewModel createStructureViewModel(@Nullable Editor editor) {
            return new SpringStructureViewModel(file, editor) {
              @Nonnull
              public Sorter[] getSorters() {
                SpringManager springManager = SpringManager.getInstance(file.getProject());
                return springManager.isSpringBeans(file) ? new Sorter[]{Sorter.ALPHA_SORTER} : Sorter.EMPTY_ARRAY;
              }
            };
          }
        };
      }
    }
    return null;
  }


}
