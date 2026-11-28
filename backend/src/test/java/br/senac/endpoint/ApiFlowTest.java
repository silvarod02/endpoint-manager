package br.senac.endpoint;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:endpoint;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "app.jwt-secret=ZGVtby10ZXN0LWtleS1mb3ItYXV0b21hdGVkLXRlc3RzLW9ubHk=",
    "app.demo=true"
})
@AutoConfigureMockMvc
class ApiFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String admin;
    private String technician;
    private String requester;

    @BeforeEach
    void authenticate() throws Exception {
        admin = token("admin");
        technician = token("tecnico");
        requester = token("solicitante");
    }

    @Test
    void authenticatesAndEnforcesRoles() throws Exception {
        mvc.perform(get("/api/assets")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/assets").header("Authorization", requester)).andExpect(status().isForbidden());
        mvc.perform(get("/api/assets").header("Authorization", technician)).andExpect(status().isOk());
        mvc.perform(get("/api/maintenances").header("Authorization", requester)).andExpect(status().isForbidden());
        send(post("/api/employees"), technician, """
            {"name":"Pessoa Teste","email":"pessoa@demo.test","department":"TI"}
            """).andExpect(status().isForbidden());
        send(post("/api/auth/login"), null, """
            {"email":"admin@demo.test","password":"incorreta"}
            """).andExpect(status().isUnauthorized());
    }

    @Test
    void managesEmployeesAssetsAssociationsAndMaintenance() throws Exception {
        send(post("/api/employees"), admin, """
            {"name":"Teste","email":"invalido","department":"TI"}
            """).andExpect(status().isBadRequest());
        long employee = id(send(post("/api/employees"), admin, """
            {"name":"Pessoa Teste","email":"inventario@demo.test","department":"TI"}
            """).andExpect(status().isCreated()));
        send(put("/api/employees/" + employee), admin, """
            {"name":"Pessoa Editada","email":"inventario@demo.test","department":"TI"}
            """).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Pessoa Editada"));
        long asset = id(send(post("/api/assets"), technician, """
            {"tag":"QA-01","name":"Notebook","category":"TI","status":"EM_USO","employeeId":%d}
            """.formatted(employee)).andExpect(status().isCreated()).andExpect(jsonPath("$.employeeId").value(employee)));
        mvc.perform(delete("/api/employees/" + employee).header("Authorization", admin)).andExpect(status().isConflict());
        send(put("/api/assets/" + asset), technician, """
            {"tag":"QA-01","name":"Notebook","category":"TI","status":"DISPONIVEL"}
            """).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISPONIVEL"));
        mvc.perform(delete("/api/employees/" + employee).header("Authorization", admin)).andExpect(status().isNoContent());
        long disposable = id(send(post("/api/assets"), technician, """
            {"tag":"QA-02","name":"Monitor","category":"TI","status":"DISPONIVEL"}
            """).andExpect(status().isCreated()));
        mvc.perform(delete("/api/assets/" + disposable).header("Authorization", technician)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/assets/" + disposable).header("Authorization", admin)).andExpect(status().isNoContent());
        int previous = json.readTree(mvc.perform(get("/api/dashboard").header("Authorization", admin))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).get("maintenances").asInt();
        send(post("/api/maintenances"), technician, """
            {"assetId":%d,"performedOn":"%s","description":"Troca de bateria"}
            """.formatted(asset, LocalDate.now())).andExpect(status().isCreated());
        mvc.perform(get("/api/dashboard").header("Authorization", admin)).andExpect(status().isOk())
            .andExpect(jsonPath("$.maintenances").value(previous + 1));
        mvc.perform(delete("/api/assets/" + asset).header("Authorization", admin)).andExpect(status().isConflict());
    }

    @Test
    void opensTracksAndClosesTicketsWithRequesterIsolation() throws Exception {
        String input = """
            {"title":"Falha no acesso","description":"Sem acesso ao sistema","priority":"ALTA"}
            """;
        id(send(post("/api/tickets"), admin, input.replace("Falha no acesso", "Chamado restrito")).andExpect(status().isCreated()));
        long ticket = id(send(post("/api/tickets"), requester, input).andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("ABERTO")));
        mvc.perform(get("/api/tickets").header("Authorization", requester)).andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.title == 'Chamado restrito')]").isEmpty());
        send(patch("/api/tickets/" + ticket), requester, """
            {"status":"ENCERRADO","resolution":"Teste"}
            """).andExpect(status().isForbidden());
        send(patch("/api/tickets/" + ticket), technician, """
            {"status":"EM_ATENDIMENTO"}
            """).andExpect(status().isOk());
        send(patch("/api/tickets/" + ticket), technician, """
            {"status":"ENCERRADO"}
            """).andExpect(status().isBadRequest());
        send(patch("/api/tickets/" + ticket), technician, """
            {"status":"ENCERRADO","resolution":"Acesso restabelecido"}
            """).andExpect(status().isOk()).andExpect(jsonPath("$.closedAt").isNotEmpty());
        mvc.perform(get("/api/tickets").header("Authorization", requester)).andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == %d)].status".formatted(ticket)).value(org.hamcrest.Matchers.contains("ENCERRADO")));
        mvc.perform(get("/api/dashboard").header("Authorization", requester)).andExpect(status().isOk())
            .andExpect(jsonPath("$.assets").doesNotExist());
    }

    private String token(String user) throws Exception {
        var result = send(post("/api/auth/login"), null, """
            {"email":"%s@demo.test","password":"EndpointDemo2026!"}
            """.formatted(user)).andExpect(status().isOk()).andReturn();
        return "Bearer " + json.readTree(result.getResponse().getContentAsByteArray()).get("token").asText();
    }

    private long id(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray()).get("id").asLong();
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               String authorization, String body) throws Exception {
        if (authorization != null) request.header("Authorization", authorization);
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
