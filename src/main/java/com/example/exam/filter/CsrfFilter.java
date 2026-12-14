package com.example.exam.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

@WebFilter(urlPatterns={"/admin/dashboard","/admin/questions","/admin/question/*","/admin/exams","/admin/exam/*","/admin/results","/admin/result/delete","/student/exam"})
public class CsrfFilter implements Filter {
    private final SecureRandom random=new SecureRandom();
    public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
        HttpServletRequest req=(HttpServletRequest)request;HttpServletResponse res=(HttpServletResponse)response;
        req.setCharacterEncoding("UTF-8");
        res.setCharacterEncoding("UTF-8");
        HttpSession session=req.getSession();String token=(String)session.getAttribute("csrfToken");
        if(token==null){byte[] bytes=new byte[32];random.nextBytes(bytes);token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);session.setAttribute("csrfToken",token);}
        if("POST".equalsIgnoreCase(req.getMethod())){String submitted=req.getParameter("csrfToken");if(submitted==null||!java.security.MessageDigest.isEqual(token.getBytes(java.nio.charset.StandardCharsets.UTF_8),submitted.getBytes(java.nio.charset.StandardCharsets.UTF_8))){res.sendError(HttpServletResponse.SC_FORBIDDEN,"Invalid form token");return;}}
        req.setAttribute("csrfToken",token);chain.doFilter(request,response);
    }
}
