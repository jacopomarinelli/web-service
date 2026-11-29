package it.esame;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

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
        String risultato = service.gestioneGET(tipo);
        resp.getWriter().write(risultato);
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