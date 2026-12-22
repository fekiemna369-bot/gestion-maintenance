package tn.enetcom.maintenance.notification.controller;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import tn.enetcom.maintenance.notification.dao.NotificationDAO;
import tn.enetcom.maintenance.notification.service.NotificationService;
import java.util.concurrent.*;

@WebListener
public class NotificationWorker implements ServletContextListener {
    private ScheduledExecutorService executor;
    @Override public void contextInitialized(ServletContextEvent event) {
        var service=new NotificationService(new NotificationDAO());
        executor=Executors.newSingleThreadScheduledExecutor();
        executor.scheduleWithFixedDelay(() -> {
            try {
                for (int i=0;i<50 && !Thread.currentThread().isInterrupted();i++)
                    if (!service.envoyerSuivante()) break;
            } catch (Exception ex) {
                event.getServletContext().log("Traitement des notifications interrompu",ex);
            }
        },5,30,TimeUnit.SECONDS);
    }
    @Override public void contextDestroyed(ServletContextEvent event) {
        if (executor!=null) executor.shutdownNow();
    }
}

