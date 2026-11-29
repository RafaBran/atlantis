package br.com.atlantis.backend.arquitetura;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Regras de arquitetura do backend. Falham o build se uma dependência proibida aparecer.
 *
 * Estrutura esperada, dentro de cada módulo:
 *   api → aplicacao → dominio
 *   infraestrutura → dominio
 */
@AnalyzeClasses(packages = "br.com.atlantis.backend", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule dominio_nao_depende_de_outras_camadas =
            noClasses().that().resideInAPackage("..dominio..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..api..", "..aplicacao..", "..infraestrutura..")
                    .because("o domínio é o centro e não conhece entrada, serviços nem persistência");

    @ArchTest
    static final ArchRule aplicacao_nao_depende_de_api =
            noClasses().that().resideInAPackage("..aplicacao..")
                    .should().dependOnClassesThat().resideInAPackage("..api..")
                    .because("a aplicação não pode depender dos contratos HTTP da camada de entrada");

    @ArchTest
    static final ArchRule aplicacao_nao_depende_de_http =
            noClasses().that().resideInAPackage("..aplicacao..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("org.springframework.web..", "org.springframework.http..")
                    .because("erros de negócio são convertidos em HTTP só na camada de entrada");

    @ArchTest
    static final ArchRule infraestrutura_nao_depende_de_camadas_superiores =
            noClasses().that().resideInAPackage("..infraestrutura..")
                    .should().dependOnClassesThat().resideInAnyPackage("..api..", "..aplicacao..")
                    .because("a persistência não pode depender de regras de negócio nem de HTTP");

    @ArchTest
    static final ArchRule api_nao_acessa_infraestrutura_diretamente =
            noClasses().that().resideInAPackage("..api..")
                    .should().dependOnClassesThat().resideInAPackage("..infraestrutura..")
                    .because("o acesso a dados passa sempre pela aplicação");

    @ArchTest
    static final ArchRule modulos_sem_ciclos =
            slices().matching("br.com.atlantis.backend.(*)..")
                    .should().beFreeOfCycles()
                    .because("módulos não podem depender uns dos outros de forma circular");
}
