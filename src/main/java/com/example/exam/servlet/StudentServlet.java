package com.example.exam.servlet;
import com.example.exam.dao.*;import com.example.exam.model.*;import jakarta.servlet.*;import jakarta.servlet.annotation.WebServlet;import jakarta.servlet.http.*;import java.io.IOException;import java.util.*;
@WebServlet(urlPatterns={"/student/dashboard","/student/exam","/student/results","/student/result"})
public class StudentServlet extends HttpServlet {
 private final QuestionDao questions=new QuestionDao();private final ResultDao results=new ResultDao();
 protected void doGet(HttpServletRequest q,HttpServletResponse s)throws ServletException,IOException{try{int uid=(int)q.getSession().getAttribute("userId");switch(q.getServletPath()){
 case "/student/dashboard"->{q.setAttribute("results",results.forStudent(uid));view(q,s,"student/dashboard.jsp");}
 case "/student/exam"->{List<Question> exam=questions.forExam();if(exam.isEmpty()){q.setAttribute("error","The exam is not ready yet. Please check back later.");}q.getSession().setAttribute("activeExam",exam);view(q,s,"student/exam.jsp");}
 case "/student/results"->{q.setAttribute("results",results.forStudent(uid));view(q,s,"student/results.jsp");}
 case "/student/result"->{int rid=Integer.parseInt(q.getParameter("id"));boolean owns=results.forStudent(uid).stream().anyMatch(r->r.getId()==rid);if(!owns){s.sendError(404);return;}q.setAttribute("answers",results.answers(rid));q.setAttribute("result",results.forStudent(uid).stream().filter(r->r.getId()==rid).findFirst().orElseThrow());view(q,s,"student/result.jsp");}
 }}catch(Exception e){throw new ServletException(e);}}
 protected void doPost(HttpServletRequest q,HttpServletResponse s)throws ServletException,IOException{try{HttpSession session=q.getSession();@SuppressWarnings("unchecked") List<Question> exam=(List<Question>)session.getAttribute("activeExam");if(exam==null||exam.isEmpty()){s.sendRedirect(q.getContextPath()+"/student/exam");return;}Map<Integer,String> answers=new HashMap<>();int score=0,total=0;for(Question x:exam){String selected=q.getParameter("q"+x.getId());if(selected!=null&&!selected.matches("[ABCD]"))selected=null;answers.put(x.getId(),selected);total+=x.getMarks();if(x.getCorrectOption().equals(selected))score+=x.getMarks();}int rid=results.save((int)session.getAttribute("userId"),score,total,answers,exam);session.removeAttribute("activeExam");s.sendRedirect(q.getContextPath()+"/student/result?id="+rid);}catch(Exception e){throw new ServletException(e);}}
 private void view(HttpServletRequest q,HttpServletResponse s,String p)throws ServletException,IOException{q.getRequestDispatcher("/WEB-INF/views/"+p).forward(q,s);}
}
