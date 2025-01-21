package Threads;

public class Callme {
    void call(String message){
        System.out.println("[" +message);
        try{
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            System.out.println("Interrupted");
        }
        System.out.println("]");
    }
}

class Caller implements Runnable{
    String msg;
    Callme target;
    Thread t;
public Caller(Callme targ,String s){
    target=targ;
    msg=s;
    t=new Thread(this);
}
    @Override
    public void run() {
  target.call(msg);
    }
}
