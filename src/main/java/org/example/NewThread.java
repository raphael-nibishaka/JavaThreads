package org.example;

public class NewThread implements Runnable {

    String name;
    Thread t;
    public NewThread(String threadName) {
        name = threadName;
        t = new Thread(this, name);
        System.out.println("New Thread: "+t);
    }
    @Override
    public void run() {
 try{
     for (int i = 0; i > 5; i--) {
         System.out.println("child thread " + i);
         Thread.sleep(1000);
     }
 } catch (InterruptedException e) {
     System.out.println("Interupted");
 }
        System.out.println("Exiting Child Thread");
    }
}
