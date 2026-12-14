package com.example.exam.servlet;

import com.example.exam.dao.UserDao;import com.example.exam.util.PasswordUtil;
import jakarta.servlet.*;import jakarta.servlet.annotation.WebServlet;import jakarta.servlet.http.*;import java.io.IOException;

@WebServlet(urlPatterns={"/login","/register","/admin-login","/logout"})
public class AuthServlet extends HttpServlet {
 private final UserDao users=new UserDao();
 protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{String path=req.getServletPath();if(path.equals("/logout")){HttpSession s=req.getSession(false);if(s!=null)s.invalidate();res.sendRedirect(req.getContextPath()+"/login");return;}req.getRequestDispatcher("/WEB-INF/views/"+(path.equals("/admin-login")?"admin/login.jsp":path.equals("/register")?"student/register.jsp":"student/login.jsp")).forward(req,res);}
 protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{String path=req.getServletPath();req.setCharacterEncoding("UTF-8");try{
  if(path.equals("/register")){String name=val(req,"name"),email=val(req,"email").toLowerCase(),password=req.getParameter("password");if(name.length()<2||email.isBlank()||password==null||password.length()<8){req.setAttribute("error","Enter your name, email, and a password of at least 8 characters.");req.getRequestDispatcher("/WEB-INF/views/student/register.jsp").forward(req,res);return;}if(users.emailExists(email)){req.setAttribute("error","An account with that email already exists.");req.getRequestDispatcher("/WEB-INF/views/student/register.jsp").forward(req,res);return;}users.register(name,email,PasswordUtil.hash(password));req.getSession(true).setAttribute("flash","Account created. You can now sign in.");res.sendRedirect(req.getContextPath()+"/login");return;}
  boolean admin=path.equals("/admin-login");String login=val(req,admin?"username":"email");UserDao.User u=admin?users.findAdmin(login):users.findStudent(login.toLowerCase());String password=req.getParameter("password");if(u==null||password==null||!PasswordUtil.verify(password,u.passwordHash())){req.setAttribute("error","Invalid username or password.");req.getRequestDispatcher("/WEB-INF/views/"+(admin?"admin/login.jsp":"student/login.jsp")).forward(req,res);return;}HttpSession old=req.getSession(false);if(old!=null)old.invalidate();HttpSession session=req.getSession(true);session.setAttribute("userId",u.id());session.setAttribute("name",u.name());session.setAttribute("role",admin?"admin":"student");res.sendRedirect(req.getContextPath()+(admin?"/admin/dashboard":"/student/dashboard"));
 }catch(Exception e){throw new ServletException(e);}}
 private String val(HttpServletRequest r,String k){String v=r.getParameter(k);return v==null?"":v.trim();}
}
