package it.esame;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/migrate")
public class JakartaMigrationServlet extends HttpServlet {
    private final Service service;

    public JakartaMigrationServlet() throws ServletException, IOException {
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
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String comando = req.getReader().readLine();

        if ("AVVIA".equals(comando)) {
            try{
                service.avviaMigrazione();
                resp.setStatus(HttpServletResponse.SC_ACCEPTED);
                resp.getWriter().write(service.ritornaConferma("Migrazione avviata", true));
            } catch(Exception e) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                resp.getWriter().write(service.ritornaConferma("Impossibile avviare la migrazione", false));
            }
        } else {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(service.ritornaConferma("Comando non riconosciuto", false));
        }

    }
}