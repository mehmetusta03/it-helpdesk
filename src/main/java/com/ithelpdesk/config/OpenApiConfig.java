package com.ithelpdesk.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * OpenAPI (Swagger) dokümantasyonu.
 *
 * Uygulama JSON REST API değil, HTML sayfaları döndüren form tabanlı bir uygulamadır. springdoc ise
 * varsayılan olarak REST varsayar (form alanlarını query parametresi, String dönüşü JSON gösterir).
 * {@link #formBasedEndpoints()} dokümanı gerçek davranışa uyarlar: POST alanları form gövdesinde
 * gönderilir, CSRF token'ı zorunludur ve başarılı işlemler yönlendirmeyle biter.
 */
@Configuration
public class OpenApiConfig {

    static final String SESSION_COOKIE = "sessionCookie";
    private static final Set<String> PUBLIC_PATHS = Set.of("/login", "/register");
    private static final String AUTH_TAG = "Kimlik Doğrulama";

    @Bean
    public OpenAPI helpdeskOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("IT Help Desk")
                        .version("v1")
                        .description("""
                                IT destek talebi sisteminin HTTP endpoint'leri.

                                - Endpoint'ler JSON değil **HTML** döndürür. POST istekleri form verisi alır ve \
                                başka bir sayfaya **yönlendirir (302)**.
                                - Kimlik doğrulama `/login` formuyla açılan oturum çereziyle (`JSESSIONID`) yapılır.
                                - Her POST isteği sayfadaki formdan alınan `_csrf` değerini içermelidir. Bu yüzden \
                                Swagger arayüzünde **Try it out** yalnızca GET istekleri için açıktır.
                                - İş kuralı hataları (geçersiz durum geçişi, yetersiz rol vb.) HTTP hata kodu değil, \
                                yönlendirilen sayfada hata mesajı olarak gösterilir."""))
                .tags(List.of(
                        new Tag().name(AUTH_TAG).description("Giriş, çıkış ve kayıt"),
                        new Tag().name("Panolar").description("Role göre dashboard ve Kanban panosu"),
                        new Tag().name("Talepler").description("Talep oluşturma, durum, atama, yorum ve çözüm notu"),
                        new Tag().name("Bildirimler").description("Uygulama içi bildirimler ve e-posta adresi"),
                        new Tag().name("Profil").description("Kullanıcının kendi bilgileri ve şifresi"),
                        new Tag().name("Raporlar").description("Yalnızca MANAGER: raporlar, audit log, eskalasyon"),
                        new Tag().name("Kullanıcılar").description("Yalnızca MANAGER: kullanıcı listesi ve roller")))
                .components(new Components().addSecuritySchemes(SESSION_COOKIE, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.COOKIE)
                        .name("JSESSIONID")
                        .description("`/login` ile giriş yapınca tarayıcıya yazılan oturum çerezi")));
    }

    @Bean
    public OpenApiCustomizer formBasedEndpoints() {
        return openApi -> {
            addSpringSecurityEndpoints(openApi);
            openApi.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                if (method == PathItem.HttpMethod.POST) {
                    moveParametersToForm(operation);
                }
                describeResponses(path, method, operation);
            }));
        };
    }

    /** POST /login ve POST /logout controller'da değil, Spring Security filtrelerinde işlenir. */
    private void addSpringSecurityEndpoints(OpenAPI openApi) {
        openApi.path("/login", openApi.getPaths().getOrDefault("/login", new PathItem()).post(new Operation()
                .addTagsItem(AUTH_TAG)
                .operationId("login")
                .summary("Giriş yap")
                .description("Başarılıysa `/dashboard`, hatalıysa `/login?error` sayfasına yönlendirir.")
                .addParametersItem(formField("username", new StringSchema()))
                .addParametersItem(formField("password", new StringSchema().format("password")))));
        openApi.path("/logout", new PathItem().post(new Operation()
                .addTagsItem(AUTH_TAG)
                .operationId("logout")
                .summary("Çıkış yap")
                .description("Oturumu kapatır ve `/login?logout` sayfasına yönlendirir.")));
    }

    private Parameter formField(String name, Schema<?> schema) {
        return new Parameter().name(name).in("query").required(true).schema(schema);
    }

    private void moveParametersToForm(Operation operation) {
        Schema<?> form = new ObjectSchema();
        List<Parameter> remaining = new ArrayList<>();
        if (operation.getParameters() != null) {
            for (Parameter parameter : operation.getParameters()) {
                if (!"query".equals(parameter.getIn())) {
                    remaining.add(parameter);
                    continue;
                }
                form.addProperty(parameter.getName(), parameter.getSchema().description(parameter.getDescription()));
                if (Boolean.TRUE.equals(parameter.getRequired())) {
                    form.addRequiredItem(parameter.getName());
                }
            }
        }
        form.addProperty("_csrf", new StringSchema().description("Sayfadaki formda gizli alan olarak bulunan CSRF token'ı"));
        form.addRequiredItem("_csrf");

        operation.setParameters(remaining.isEmpty() ? null : remaining);
        operation.setRequestBody(new RequestBody().required(true).content(new Content()
                .addMediaType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED_VALUE,
                        new MediaType().schema(form))));
    }

    private void describeResponses(String path, PathItem.HttpMethod method, Operation operation) {
        boolean post = method == PathItem.HttpMethod.POST;
        boolean secured = !PUBLIC_PATHS.contains(path);
        ApiResponses responses = new ApiResponses();

        if (!post) {
            responses.addApiResponse("200", new ApiResponse().description("HTML sayfası").content(new Content()
                    .addMediaType(org.springframework.http.MediaType.TEXT_HTML_VALUE,
                            new MediaType().schema(new StringSchema()))));
        }
        if (post || secured) {
            String description = post ? "İşlem sonrası ilgili sayfaya yönlendirme" : "Oturum yoksa `/login` sayfasına yönlendirme";
            if (post && secured) {
                description += "; oturum yoksa `/login`";
            }
            responses.addApiResponse("302", new ApiResponse().description(description)
                    .addHeaderObject("Location", new Header().schema(new StringSchema())));
        }
        if (post) {
            responses.addApiResponse("403", new ApiResponse().description(path.startsWith("/manager/")
                    ? "CSRF token'ı eksik/geçersiz veya kullanıcı MANAGER değil" : "CSRF token'ı eksik veya geçersiz"));
        } else if (path.startsWith("/manager/")) {
            responses.addApiResponse("403", new ApiResponse().description("Kullanıcı MANAGER değil"));
        }
        operation.setResponses(responses);
        if (secured) {
            operation.addSecurityItem(new SecurityRequirement().addList(SESSION_COOKIE));
        }
    }
}
