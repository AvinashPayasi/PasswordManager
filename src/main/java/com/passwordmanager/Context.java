package com.passwordmanager;

public class Context {

    private final InputUtil inputUtil=new InputUtil();
    private final Terminal terminal=new Terminal();
    private Session session;
    private ForgetPasswordSession forgetPasswordSession;

    public InputUtil getInputUtil(){
        return inputUtil;
    }

    public Terminal getTerminal(){
        return terminal;
    }

    public void setCurrentUser(Session session){
        this.session = session;
    }

    public Session getCurrentUser() {
        return session;
    }

    public void setForgetPasswordSession(ForgetPasswordSession forgetPasswordSession){
        this.forgetPasswordSession=forgetPasswordSession;
    }

    public ForgetPasswordSession getForgetPasswordSession(){
        return forgetPasswordSession;
    }

    public void logOut(){
        if(session !=null) {
            session.destroy();
            session =null;
        }
        if(forgetPasswordSession!=null) {
            forgetPasswordSession.destroy();
            deleteForgetPasswordSession();
        }
    }

    public void deleteForgetPasswordSession(){
        forgetPasswordSession=null;
    }
}
