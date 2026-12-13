package it.esame;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet("/migrate")
public class JavaxMigrationServlet extends HttpServlet {
    private final Service service;

    public JavaxMigrationServlet() throws ServletException, IOException {
            service = new Service();
    }

    private void setCors(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        setCors(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setStatus(HttpServletResponse.SC_OK);
        String tipo = req.getParameter("tipo");

        if (!"completo".equals(tipo) && !"leggero".equals(tipo)) {
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return;
        }
        resp.setStatus(HttpServletResponse.SC_OK);
        String risultato;
        try {
            risultato = service.gestioneGET(tipo);
            resp.getWriter().write(risultato);
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("Errore interno: " + e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        setCors(resp);
        String comando = req.getReader().readLine();
        if (comando.equals("AVVIA")) {
            service.avviaMigrazione();
            resp.setStatus(HttpServletResponse.SC_OK);
        } else {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }

    }
}