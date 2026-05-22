package org.taskmanager.controller;

import org.taskmanager.model.Project;
import org.taskmanager.service.ProjectService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ProjectDialogController {

    @FXML private TextField projectTitleField;
    @FXML private TextArea projectDescriptionArea;

    private ProjectService projectService = new ProjectService();

    @FXML
    void onSaveClicked(ActionEvent event) {
        String title = projectTitleField.getText().trim();
        String description = projectDescriptionArea.getText().trim();

        if (title.isEmpty()) {
            return;
        }

        try {
            Project newProject = new Project();
            newProject.setProjectTitle(title);
            newProject.setDescription(description);

            projectService.createProject(newProject);
            closeWindow(event);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    void onCancelClicked(ActionEvent event) {
        closeWindow(event);
    }

    protected void closeWindow(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
    }
}