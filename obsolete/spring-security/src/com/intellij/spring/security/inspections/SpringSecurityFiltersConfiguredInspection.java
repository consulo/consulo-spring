package com.intellij.spring.security.inspections;

import com.intellij.spring.SpringBundle;
import com.intellij.spring.model.SpringUtils;
import com.intellij.spring.model.highlighting.SpringBeanInspectionBase;
import com.intellij.spring.model.xml.beans.Beans;
import com.intellij.spring.security.SpringSecurityBundle;
import com.intellij.spring.security.constants.SpringSecurityClassesConstants;
import com.intellij.spring.security.util.SpringSecurityUtil;
import java.util.function.Function;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * @author Serega.Vasiliev
 */
public class SpringSecurityFiltersConfiguredInspection extends SpringBeanInspectionBase {


  public SpringSecurityFiltersConfiguredInspection() {
  }

  public void checkFileElement(DomFileElement<Beans> domFileElement, DomElementAnnotationHolder holder) {
    Module module = domFileElement.getModule();
    if (module == null) {
      return;
    }
    VirtualFile virtualFile = domFileElement.getFile().getVirtualFile();
    if (virtualFile == null) {
      return;
    }

    if (SpringSecurityUtil.isSpringSecurityUsed(domFileElement)) {
      Collection<WebFacet> webFacets = WebFacet.getInstances(module);
      if (webFacets.size() > 0 && !SpringSecurityUtil.isFilterConfigured(webFacets)) {
        holder.createProblem(domFileElement, HighlightSeverity.WARNING, SpringSecurityBundle.message("spring.security.filter.not.configured"),
                         new AddSecurityFilterInWebXmlFix(module));
      }
    }
  }


  @NotNull
  public HighlightDisplayLevel getDefaultLevel() {
    return HighlightDisplayLevel.WARNING;
  }

  @Nls
  @NotNull
  public String getDisplayName() {
    return SpringSecurityBundle.message("filters.configuration.inspection");
  }

  @NonNls
  @NotNull
  public String getShortName() {
    return "SpringSecurityFiltersConfiguredInspection";
  }

  private static class AddSecurityFilterInWebXmlFix implements LocalQuickFix, IntentionAction {
    protected final Module myModule;

    protected AddSecurityFilterInWebXmlFix(@NotNull Module module) {
      myModule = module;
    }

    @NotNull
    public String getName() {
      return SpringSecurityBundle.message("add.security.filter", SpringSecurityClassesConstants.DELEGATING_FILTER_PROXY);
    }

    @NotNull
    public String getText() {
      return getName();
    }

    @NotNull
    public String getFamilyName() {
      return SpringBundle.message("model.bean.quickfix.family");
    }

    public boolean isAvailable(@NotNull Project project, Editor editor, PsiFile file) {
      return true;
    }

    public void invoke(@NotNull Project project, Editor editor, PsiFile file) throws IncorrectOperationException {
      doFix(project);
      DomElementAnnotationsManager.getInstance(project).dropAnnotationsCache();
      DaemonCodeAnalyzer.getInstance(project).restart();
    }

    public boolean startInWriteAction() {
      return false;
    }

    public void applyFix(@NotNull Project project, @NotNull ProblemDescriptor descriptor) {
      doFix(project);
      DomElementAnnotationsManager.getInstance(project).dropAnnotationsCache();
      DaemonCodeAnalyzer.getInstance(project).restart();
    }

    protected void doFix(final Project project) {
      Predicate<WebApp> processor = new Predicate<WebApp>() {
        public boolean test(final WebApp webApp) {
          new WriteCommandAction<WebApp>(project) {
            @Override
            protected void run(Result<WebApp> webAppResult) throws Throwable {
              if (webApp != null) {
                String filterName = suggestFilterName(webApp);

                Filter filter = webApp.addFilter();
                filter.getFilterName().setStringValue(filterName);
                filter.getFilterClass().setStringValue(SpringSecurityClassesConstants.DELEGATING_FILTER_PROXY);

                FilterMapping filterMapping = webApp.addFilterMapping();
                filterMapping.getFilterName().setStringValue(filterName);
                filterMapping.addUrlPattern().setStringValue("/*");
                SpringUtils.navigate(filter);
              }
            }

            private String suggestFilterName(WebApp webApp) {
              List<String> names = ContainerUtil.mapNotNull(webApp.getFilters(), filter -> filter.getFilterName().getStringValue());
              String suggestedName = "filterChainProxy";
              String resultName = suggestedName;
              int index = 0;
              while (names.contains(resultName)) {
                resultName = suggestedName + (++index);
              }
              return resultName;
            }
          }.execute();
          return false;
        }
      };

      processWebApp(processor);
    }

    public void processWebApp(final Predicate<WebApp> processor) {
      Collection<WebFacet> webFacets = WebFacet.getInstances(myModule);
      if (webFacets.size() == 0) return;
      if (webFacets.size() == 1) {
        processor.test(webFacets.iterator().next().getRoot());
      }
      else {
        final ArrayList<WebFacet> list = new ArrayList<WebFacet>(webFacets);

        BaseListPopupStep<WebFacet> step = new BaseListPopupStep<WebFacet>(SpringSecurityBundle.message("choose.web.set"), list) {
          @Override
          public PopupStep onChosen(WebFacet selectedValue, boolean finalChoice) {
            processor.process(selectedValue.getRoot());
            return FINAL_CHOICE;
          }
        };

        JBPopupFactory.getInstance().createListPopup(step).showInBestPositionFor(DataManager.getInstance().getDataContext());
      }
    }
  }
}