package org.example.mgnrega.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class SimpleCorsFilter implements Filter {
    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletResponse r = (HttpServletResponse) res;
        r.setHeader("Access-Control-Allow-Origin", "http://localhost:5173");
        r.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        r.setHeader("Access-Control-Allow-Headers", "Content-Type,Authorization");
        r.setHeader("Access-Control-Allow-Credentials", "true");
        chain.doFilter(req, res);
    }
}
