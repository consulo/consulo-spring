package com.intellij.spring.impl.ide.usages;

import consulo.util.concurrent.coroutine.Coroutine;
import consulo.navigation.NavigationResult;
import consulo.navigation.NavigationRequest;
import consulo.navigation.NavigateOptions;
import consulo.navigation.Navigatable;
import com.intellij.spring.impl.ide.SpringBundle;
import com.intellij.spring.impl.ide.SpringManager;
import com.intellij.spring.impl.ide.model.SpringUtils;
import com.intellij.spring.impl.ide.model.xml.DomSpringBean;
import consulo.dataContext.DataSink;
import consulo.dataContext.UiDataProvider;
import consulo.language.editor.LangDataKeys;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.logging.Logger;
import consulo.project.Project;
import consulo.spring.impl.SpringIcons;
import consulo.ui.image.Image;
import consulo.usage.Usage;
import consulo.usage.UsageGroup;
import consulo.usage.UsageInfo;
import consulo.usage.UsageView;
import consulo.usage.rule.PsiElementUsage;
import consulo.usage.rule.UsageGroupingRule;
import consulo.util.dataholder.Key;
import consulo.virtualFileSystem.status.FileStatus;
import consulo.virtualFileSystem.status.FileStatusManager;
import consulo.xml.dom.DomElement;
import consulo.xml.dom.DomUtil;
import consulo.xml.language.psi.XmlElement;
import consulo.xml.language.psi.XmlFile;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

public class SpringBeansGroupingRule implements UsageGroupingRule {
    private static final Logger LOG = Logger.getInstance(SpringBeansGroupingRule.class);

    @Override
    public UsageGroup groupUsage(Usage usage) {
        if (usage instanceof PsiElementUsage) {
            PsiElement psiElement = ((PsiElementUsage) usage).getElement();

            PsiFile psiFile = psiElement.getContainingFile();
            Project project = psiElement.getProject();
            if (psiFile instanceof XmlFile && SpringManager.getInstance(project).isSpringBeans((XmlFile) psiFile)) {
                DomElement domElement = DomUtil.getDomElement(psiElement);
                if (domElement != null) {
                    DomSpringBean springBean = domElement.getParentOfType(DomSpringBean.class, false);
                    if (springBean != null) {
                        return new SpringBeansUsageGroup(springBean);
                    }
                }
            }
        }
        return null;
    }

    private static class SpringBeansUsageGroup implements UsageGroup, UiDataProvider {
        private final String myName;
        private final DomSpringBean myBean;

        public SpringBeansUsageGroup(@Nonnull DomSpringBean bean) {
            myBean = bean;
            String beanName = bean.getPresentation().getElementName();
            myName = beanName == null ? SpringBundle.message("spring.bean.with.unknown.name") : beanName;

            update();
        }

        @Override
        public void update() {
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }

            SpringBeansUsageGroup that = (SpringBeansUsageGroup) o;

            if (!myBean.equals(that.myBean)) {
                return false;
            }
            if (!myName.equals(that.myName)) {
                return false;
            }

            return true;
        }

        @Override
        public int hashCode() {
            int result;
            result = myName.hashCode();
            result = 31 * result + myBean.hashCode();
            return result;
        }

        @Override
        public Image getIcon() {
            return SpringIcons.SpringBean;
        }

        @Override
        @Nonnull
        public String getText(UsageView view) {
            return myName;
        }

        @Nonnull
        public DomSpringBean getBean() {
            return myBean;
        }

        @Override
        public FileStatus getFileStatus() {
            return isValid() ? FileStatusManager.getInstance(myBean.getPsiManager().getProject())
                .getStatus(DomUtil.getFile(getBean()).getVirtualFile()) : null;
        }

        @Override
        public boolean isValid() {
            return getBean().isValid();
        }

        @Override
        public Coroutine<NavigationRequest, NavigationResult> navigateAsync() {
            return Navigatable.uiNavigation(request -> {
                if (isValid()) {
                    SpringUtils.navigate(myBean);
                }
            });
        }

        @Override
        public NavigateOptions calcNavigateOptions() {
            return NavigateOptions.of(isValid());
        }

        @Override
        public int compareTo(UsageGroup usageGroup) {
            if (!(usageGroup instanceof SpringBeansUsageGroup)) {
                LOG.error("MethodUsageGroup expected but " + usageGroup.getClass() + " found");
            }

            return myName.compareTo(((SpringBeansUsageGroup) usageGroup).myName);
        }

        @Override
        public void uiDataSnapshot(DataSink sink) {
            sink.lazy(LangDataKeys.PSI_ELEMENT, this::getPsiElement);
            sink.lazy(UsageView.USAGE_INFO_KEY, () -> {
                PsiElement element = getPsiElement();
                return element != null ? new UsageInfo(element) : null;
            });
        }

        @Nullable
        private XmlElement getPsiElement() {
            return getBean().getXmlElement();
        }
    }
}
