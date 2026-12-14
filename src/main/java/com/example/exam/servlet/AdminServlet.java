package com.example.exam.servlet;
import com.example.exam.dao.*;import com.example.exam.model.Question;import com.example.exam.util.Database;
import jakarta.servlet.*;import jakarta.servlet.annotation.WebServlet;import jakarta.servlet.http.*;import java.io.IOException;
@WebServlet(urlPatterns={"/admin/dashboard","/admin/questions","/admin/question/save","/admin/question/delete","/admin/results","/admin/result"})
public class AdminServlet extends HttpServlet {
 private final QuestionDao questions=new QuestionDao();private final ResultDao results=new ResultDao();
 protected void doGet(HttpServletRequest q,HttpServletResponse s)throws ServletException,IOException{try{switch(q.getServletPath()){
  case "/admin/dashboard"->{q.setAttribute("questionCount",questions.all().size());q.setAttribute("results",results.all());view(q,s,"admin/dashboard.jsp");}
  case "/admin/questions"->{q.setAttribute("questions",questions.all());String id=q.getParameter("edit");if(id!=null)q.setAttribute("question",questions.find(Integer.parseInt(id)));view(q,s,"admin/questions.jsp");}
  case "/admin/results"->{q.setAttribute("results",results.all());view(q,s,"admin/results.jsp");}
  case "/admin/result"->{q.setAttribute("answers",results.answers(Integer.parseInt(q.getParameter("id"))));view(q,s,"admin/result.jsp");}
 }}catch(Exception e){throw new ServletException(e);}}
 protected void doPost(HttpServletRequest q,HttpServletResponse s)throws ServletException,IOException{q.setCharacterEncoding("UTF-8");try{if(q.getServletPath().equals("/admin/question/delete")){questions.delete(Integer.parseInt(q.getParameter("id")));}else{Question x=new Question();String id=q.getParameter("id");if(id!=null&&!id.isBlank())x.setId(Integer.parseInt(id));x.setText(q.getParameter("text").trim());x.setOptionA(q.getParameter("a").trim());x.setOptionB(q.getParameter("b").trim());x.setOptionC(q.getParameter("c").trim());x.setOptionD(q.getParameter("d").trim());x.setCorrectOption(q.getParameter("correct"));x.setMarks(Math.max(1,Integer.parseInt(q.getParameter("marks"))));if(x.getText().isBlank()||x.getOptionA().isBlank()||x.getOptionB().isBlank()||x.getOptionC().isBlank()||x.getOptionD().isBlank()||x.getCorrectOption()==null||!x.getCorrectOption().matches("[ABCD]"))throw new IllegalArgumentException("Complete all question fields.");questions.save(x);}s.sendRedirect(q.getContextPath()+"/admin/questions");}catch(Exception e){throw new ServletException(e);}}
 private void view(HttpServletRequest q,HttpServletResponse s,String path)throws ServletException,IOException{q.getRequestDispatcher("/WEB-INF/views/"+path).forward(q,s);}
}
