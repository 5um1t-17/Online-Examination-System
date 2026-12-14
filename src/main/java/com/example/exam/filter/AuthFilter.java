package com.example.exam.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebFilter(urlPatterns={"/admin/*","/student/*"})
public class AuthFilter implements Filter {
    public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
        HttpServletRequest req=(HttpServletRequest)request;HttpServletResponse res=(HttpServletResponse)response;
        HttpSession session=req.getSession(false);String role=session==null?null:(String)session.getAttribute("role");
        boolean adminPath=req.getServletPath().startsWith("/admin/");
        if((adminPath&&"admin".equals(role))||(!adminPath&&"student".equals(role))){chain.doFilter(request,response);return;}
        res.sendRedirect(req.getContextPath()+(adminPath?"/admin-login":"/login"));
    }
}
