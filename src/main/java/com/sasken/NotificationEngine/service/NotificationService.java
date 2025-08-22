package com.sasken.NotificationEngine.service;

import com.sasken.NotificationEngine.model.Training;
import com.sasken.NotificationEngine.repository.TrainingRepository;
import com.sasken.NotificationEngine.EmailService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NotificationService {

    private final TrainingRepository trainingRepository;
    private final EmailService emailService;

    public NotificationService(TrainingRepository trainingRepository, EmailService emailService) {
        this.trainingRepository = trainingRepository;
        this.emailService = emailService;
    }

    // Runs every minute
    @Scheduled(fixedRate = 60000)
    public void sendNotifications() {
        List<Training> trainings = trainingRepository.findAll();
        LocalDateTime now = LocalDateTime.now();

        for (Training training : trainings) {
            LocalDateTime dueDate = training.getDueDate();
            if (dueDate == null) {
                System.out.println("Warning: Training ID " + training.getId() + " has a null due date. Skipping scheduled notification.");
                continue;
            }

            Duration duration = Duration.between(now, dueDate);

            long minutesLeft = duration.toMinutes();
            long hoursLeft = duration.toHours();
            long daysLeft = duration.toDays();

            // ⭐ NEW: Create a dynamic and professional email body
            String emailBody = String.format(
                    "Greetings from Sasken Technologies,\n\n" +
                            "This is a friendly reminder that your upcoming training is scheduled shortly.\n\n" +
                            "Training: %s\n" +
                            "Trainer: %s\n" +
                            "Scheduled for: %s\n\n" +
                            "We look forward to seeing you there!\n\n" +
                            "Best regards,\n" +
                            "The Sasken Team",
                    training.getTitle(),
                    training.getTrainerName(),
                    dueDate
            );

            // Only send if due date is in the future
            if (dueDate.isAfter(now)) {
                if (daysLeft == 2 && !training.isNotifiedTwoDaysBefore()) {
                    emailService.sendSimpleEmail(training.getUserEmail(), "Training Reminder - 2 Days Left", emailBody);
                    training.setNotifiedTwoDaysBefore(true);
                } else if (daysLeft == 1 && !training.isNotifiedOneDayBefore()) {
                    emailService.sendSimpleEmail(training.getUserEmail(), "Training Reminder - 1 Day Left", emailBody);
                    training.setNotifiedOneDayBefore(true);
                } else if (hoursLeft == 1 && !training.isNotifiedOneHourBefore()) {
                    emailService.sendSimpleEmail(training.getUserEmail(), "Training Reminder - 1 Hour Left", emailBody);
                    training.setNotifiedOneHourBefore(true);
                } else if (minutesLeft <= 30 && minutesLeft > 0 && !training.isNotifiedThirtyMinutesBefore()) {
                    String subject = String.format("Training Reminder - %d Minutes Left", minutesLeft);
                    emailService.sendSimpleEmail(training.getUserEmail(), subject, emailBody);
                    training.setNotifiedThirtyMinutesBefore(true);
                }
            }
            trainingRepository.save(training);
        }
    }

    // Inside your NotificationService.java file

    public void sendManualNotification(Long trainingId) {
        Optional<Training> optionalTraining = trainingRepository.findById(trainingId);
        if (optionalTraining.isPresent()) {
            Training training = optionalTraining.get();
            String subject = "Manual Notification: Your Training Reminder";

            // ⭐ UPDATED: Using the same formatted template for consistency ⭐
            String body = String.format(
                    "Greetings from Sasken Technologies,\n\n" +
                            "This is a manual notification for your training:\n\n" +
                            "Training: %s\n" +
                            "Trainer: %s\n" +
                            "Scheduled for: %s\n\n" +
                            "If you have any questions, please contact your trainer.\n\n" +
                            "Best regards,\n" +
                            "The Sasken Team",
                    training.getTitle(),
                    training.getTrainerName(),
                    training.getDueDate()
            );

            emailService.sendSimpleEmail(training.getUserEmail(), subject, body);
            System.out.println("Manual notification sent for Training ID: " + trainingId + " to " + training.getUserEmail());

            // Update the flag and save it to the database
            training.setNotifiedThirtyMinutesBefore(true);
            trainingRepository.save(training);

        } else {
            throw new RuntimeException("Training not found with ID: " + trainingId);
        }
    }
}