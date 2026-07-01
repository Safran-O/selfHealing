package com.example.selfhealing.service;

import com.example.selfhealing.dto.RegistrationRequest;
import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CsvStorageService {

    private static final String CSV_FILE = "users.csv";

    public void saveUser(RegistrationRequest request) throws IOException {
        Path path = Paths.get(CSV_FILE);
        boolean exists = Files.exists(path);

        try (FileWriter fw = new FileWriter(CSV_FILE, true);
             PrintWriter pw = new PrintWriter(fw)) {

            Field[] fields = RegistrationRequest.class.getDeclaredFields();
            
            // Write header if file is new
            if (!exists) {
                String header = List.of(fields).stream()
                        .map(Field::getName)
                        .collect(Collectors.joining(","));
                pw.println(header);
            }

            // Write values
            List<String> values = new ArrayList<>();
            for (Field field : fields) {
                field.setAccessible(true);
                try {
                    Object value = field.get(request);
                    values.add(value != null ? value.toString() : "");
                } catch (IllegalAccessException e) {
                    values.add("");
                }
            }
            pw.println(String.join(",", values));
        }
    }

    public RegistrationRequest findUser(String username, String password) throws IOException {
        Path path = Paths.get(CSV_FILE);
        if (!Files.exists(path)) {
            return null;
        }

        List<String> lines = Files.readAllLines(path);
        if (lines.isEmpty()) {
            return null;
        }

        String[] headers = lines.get(0).split(",");
        int userIdx = -1;
        int passIdx = -1;

        for (int i = 0; i < headers.length; i++) {
            if (headers[i].equalsIgnoreCase("username")) userIdx = i;
            if (headers[i].equalsIgnoreCase("password")) passIdx = i;
        }

        if (userIdx == -1 || passIdx == -1) {
            return null;
        }

        for (int i = 1; i < lines.size(); i++) {
            String[] values = lines.get(i).split(",");
            if (values.length > userIdx && values.length > passIdx) {
                if (values[userIdx].equals(username) && values[passIdx].equals(password)) {
                    // Map back to RegistrationRequest
                    RegistrationRequest user = new RegistrationRequest();
                    for (int j = 0; j < headers.length && j < values.length; j++) {
                        setFieldValue(user, headers[j], values[j]);
                    }
                    return user;
                }
            }
        }

        return null;
    }

    private void setFieldValue(RegistrationRequest obj, String fieldName, String value) {
        try {
            Field field = RegistrationRequest.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(obj, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            // Ignore if field doesn't exist anymore or can't be set
        }
    }
}
