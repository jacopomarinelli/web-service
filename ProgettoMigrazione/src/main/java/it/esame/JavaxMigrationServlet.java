package it.esame;

import java.io.IOException;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/migrate")
public class JavaxMigrationServlet extends HttpServlet {
    private final MigrationService service = new MigrationService();

    private void setCors(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        setCors(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setStatus(HttpServletResponse.SC_OK);
        String tipo = req.getParameter("tipo");
        resp.getWriter().write(service.gestioneGET(tipo));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        setCors(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String tabella = req.getParameter("tabella");

        int status = service.avviaMigrazione(tabella);
        resp.setStatus(status);
        resp.getWriter().write(service.getStatoJson());
    }
}