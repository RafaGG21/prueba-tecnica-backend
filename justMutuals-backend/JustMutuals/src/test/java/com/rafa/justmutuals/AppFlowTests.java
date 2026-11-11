package com.rafa.justmutuals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.rafa.justmutuals.auth.MailService;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class AppFlowTests {

    @Autowired
    WebApplicationContext context;

    @MockitoBean
    MailService mailService;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String register(String email, String name) throws Exception {
        String body = mvc.perform(json(post("/api/auth/register"),
                        "{\"email\":\"%s\",\"password\":\"secreto123\",\"displayName\":\"%s\"}".formatted(email, name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder b, String body) {
        return b.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder b, String token) {
        return b.header("Authorization", "Bearer " + token);
    }

    @Test
    void fullFlow() throws Exception {
        // Sin token -> 401
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());

        String ana = register("ana@test.com", "Ana");
        String luis = register("luis@test.com", "Luis");
        String lejos = register("lejos@test.com", "Lejos");

        // Email duplicado -> 409
        mvc.perform(json(post("/api/auth/register"),
                        "{\"email\":\"ANA@test.com\",\"password\":\"secreto123\",\"displayName\":\"X\"}"))
                .andExpect(status().isConflict());

        // Login correcto e incorrecto
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"ana@test.com\",\"password\":\"secreto123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"ana@test.com\",\"password\":\"mal\"}"))
                .andExpect(status().isUnauthorized());

        // Registro en un paso con gustos y planes
        String marta = mvc.perform(json(post("/api/auth/register"), """
                        {"email":"marta@test.com","password":"secreto123","displayName":"Marta",
                         "interests":["Yoga"],"plans":["Hacer una ruta","ir al cine"]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.profileComplete").value(true))
                .andExpect(jsonPath("$.user.plans[0]").value("hacer una ruta"))
                .andReturn().getResponse().getContentAsString();
        marta = JsonPath.read(marta, "$.token");

        // Perfil incompleto hasta tener gustos y planes
        mvc.perform(auth(get("/api/users/me"), ana)).andExpect(jsonPath("$.profileComplete").value(false));
        mvc.perform(auth(json(put("/api/users/me"),
                        "{\"displayName\":\"Ana\",\"interests\":[\"cine\"],\"plans\":[]}"), ana))
                .andExpect(status().isBadRequest());

        // Perfiles con gustos, planes y ubicacion (Madrid centro, a ~3 km, y Barcelona)
        mvc.perform(auth(json(put("/api/users/me"), """
                        {"displayName":"Ana","interests":["Senderismo","cine","Juegos de mesa"],
                         "plans":["Ir al cine","hacer una ruta"]}"""), ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interests[0]").value("cine"))
                .andExpect(jsonPath("$.plans[0]").value("hacer una ruta"))
                .andExpect(jsonPath("$.profileComplete").value(true));
        mvc.perform(auth(json(put("/api/users/me"), """
                {"displayName":"Luis","interests":["cine","juegos de mesa","futbol"],
                 "plans":["ir al cine","ver un partido"]}"""), luis));
        mvc.perform(auth(json(put("/api/users/me"),
                "{\"displayName\":\"Lejos\",\"interests\":[\"cine\"],\"plans\":[\"ir al cine\"]}"), lejos));

        // Sin ubicacion -> 409
        mvc.perform(auth(get("/api/users/nearby"), ana)).andExpect(status().isConflict());

        mvc.perform(auth(json(put("/api/users/me/location"), "{\"latitude\":40.4168,\"longitude\":-3.7038}"), ana));
        mvc.perform(auth(json(put("/api/users/me/location"), "{\"latitude\":40.4400,\"longitude\":-3.6900}"), luis));
        mvc.perform(auth(json(put("/api/users/me/location"), "{\"latitude\":40.4200,\"longitude\":-3.7000}"), marta));
        mvc.perform(auth(json(put("/api/users/me/location"), "{\"latitude\":41.3874,\"longitude\":2.1686}"), lejos));

        // Luis: 2 gustos + 1 plan en comun (score 3); Marta: 0 gustos + 2 planes (score 2)
        String nearby = mvc.perform(auth(get("/api/users/nearby?radiusKm=25"), ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].displayName").value("Luis"))
                .andExpect(jsonPath("$[0].sharedInterests.length()").value(2))
                .andExpect(jsonPath("$[0].sharedPlans[0]").value("ir al cine"))
                .andExpect(jsonPath("$[0].score").value(3))
                .andExpect(jsonPath("$[1].displayName").value("Marta"))
                .andExpect(jsonPath("$[1].score").value(2))
                .andReturn().getResponse().getContentAsString();
        String luisId = JsonPath.read(nearby, "$[0].id");
        double distance = ((Number) JsonPath.read(nearby, "$[0].distanceKm")).doubleValue();
        assertThat(distance).isBetween(2.0, 4.0);

        // Barcelona esta a ~500 km: fuera incluso del radio maximo (300 km)
        mvc.perform(auth(get("/api/users/nearby?radiusKm=1000"), ana))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(auth(get("/api/users/nearby?interest=futbol"), ana))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(auth(get("/api/users/nearby?plan=Hacer una ruta"), ana))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].displayName").value("Marta"));
        mvc.perform(auth(get("/api/users/plans/popular"), ana))
                .andExpect(jsonPath("$[0].value").value("ir al cine"))
                .andExpect(jsonPath("$[0].users").value(4));

        // Chat
        String conv = mvc.perform(auth(json(post("/api/chats"), "{\"userId\":\"" + luisId + "\"}"), ana))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String convId = JsonPath.read(conv, "$.id");
        // Abrirlo otra vez devuelve el mismo
        mvc.perform(auth(json(post("/api/chats"), "{\"userId\":\"" + luisId + "\"}"), ana))
                .andExpect(jsonPath("$.id").value(convId));

        String sent = mvc.perform(auth(json(post("/api/chats/" + convId + "/messages"), "{\"content\":\"Hola Luis!\"}"), ana))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.mine").value(true))
                .andReturn().getResponse().getContentAsString();
        int firstId = JsonPath.read(sent, "$.id");

        mvc.perform(auth(get("/api/chats"), luis))
                .andExpect(jsonPath("$[0].unread").value(1))
                .andExpect(jsonPath("$[0].otherUserName").value("Ana"))
                .andExpect(jsonPath("$[0].lastMessage").value("Hola Luis!"));
        mvc.perform(auth(get("/api/chats/" + convId + "/messages"), luis))
                .andExpect(jsonPath("$[0].content").value("Hola Luis!"))
                .andExpect(jsonPath("$[0].mine").value(false));
        mvc.perform(auth(get("/api/chats"), luis)).andExpect(jsonPath("$[0].unread").value(0));

        mvc.perform(auth(json(post("/api/chats/" + convId + "/messages"), "{\"content\":\"Hola Ana\"}"), luis));
        mvc.perform(auth(get("/api/chats/" + convId + "/messages?afterId=" + firstId), ana))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content").value("Hola Ana"));

        // Un tercero no puede leer el chat
        mvc.perform(auth(get("/api/chats/" + convId + "/messages"), lejos)).andExpect(status().isNotFound());

        // Grupos de WhatsApp
        mvc.perform(auth(json(post("/api/groups"),
                        "{\"name\":\"Rutas Madrid\",\"inviteLink\":\"https://google.com/x\",\"interest\":\"senderismo\"}"), luis))
                .andExpect(status().isBadRequest());
        String group = mvc.perform(auth(json(post("/api/groups"),
                        "{\"name\":\"Rutas Madrid\",\"description\":\"Salidas los domingos\",\"inviteLink\":\"https://chat.whatsapp.com/AbCdEfGhIj12345\",\"interest\":\"Senderismo\",\"city\":\"Madrid\",\"useMyLocation\":true}"), luis))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String groupId = JsonPath.read(group, "$.id");
        mvc.perform(auth(json(post("/api/groups"),
                        "{\"name\":\"Cine online\",\"inviteLink\":\"https://chat.whatsapp.com/ZZZZZZZZZZ99999\",\"interest\":\"cine\"}"), lejos))
                .andExpect(status().isCreated());
        mvc.perform(auth(json(post("/api/groups"),
                        "{\"name\":\"Futbol BCN\",\"inviteLink\":\"https://chat.whatsapp.com/YYYYYYYYYY99999\",\"interest\":\"futbol\",\"useMyLocation\":true}"), lejos))
                .andExpect(status().isCreated());

        mvc.perform(auth(get("/api/groups?radiusKm=50"), ana))
                .andExpect(jsonPath("$.length()").value(2)) // Rutas Madrid (local) + Cine online
                .andExpect(jsonPath("$[0].matchesMe").value(true));
        mvc.perform(auth(get("/api/groups?q=domingos"), ana))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Rutas Madrid"));

        mvc.perform(auth(delete("/api/groups/" + groupId), ana)).andExpect(status().isForbidden());
        mvc.perform(auth(delete("/api/groups/" + groupId), luis)).andExpect(status().isNoContent());

        // Logout invalida el token
        mvc.perform(auth(post("/api/auth/logout"), lejos)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/users/me"), lejos)).andExpect(status().isUnauthorized());
    }

    @Test
    void forgotAndResetPassword() throws Exception {
        String token = register("olvido@test.com", "Olvido");

        // Email desconocido: misma respuesta, sin enviar nada
        mvc.perform(json(post("/api/auth/forgot-password"), "{\"email\":\"nadie@test.com\"}"))
                .andExpect(status().isOk());

        mvc.perform(json(post("/api/auth/forgot-password"), "{\"email\":\"olvido@test.com\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(mailService).send(eq("olvido@test.com"), contains("Restablecer"), bodyCaptor.capture());
        Matcher m = Pattern.compile("http://localhost:4200/reset-password\\?token=([A-Za-z0-9_-]+)")
                .matcher(bodyCaptor.getValue());
        assertThat(m.find()).isTrue();
        String resetToken = m.group(1);

        mvc.perform(json(post("/api/auth/reset-password"),
                        "{\"token\":\"%s\",\"newPassword\":\"nuevaClave1\"}".formatted(resetToken)))
                .andExpect(status().isOk());
        // Token de un solo uso
        mvc.perform(json(post("/api/auth/reset-password"),
                        "{\"token\":\"%s\",\"newPassword\":\"otraClave22\"}".formatted(resetToken)))
                .andExpect(status().isBadRequest());

        // Las sesiones antiguas se cierran; la nueva contrasena funciona y la vieja no
        mvc.perform(auth(get("/api/users/me"), token)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"olvido@test.com\",\"password\":\"secreto123\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), "{\"email\":\"olvido@test.com\",\"password\":\"nuevaClave1\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void corsAllowsAngularDevServer() throws Exception {
        mvc.perform(options("/api/users/me")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
        mvc.perform(options("/api/users/me")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
        verify(mailService, never()).send(anyString(), anyString(), anyString());
    }
}
