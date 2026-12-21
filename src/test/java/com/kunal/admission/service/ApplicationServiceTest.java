package com.kunal.admission.service;

import com.kunal.admission.datavalues.AdmissionStatus;
import com.kunal.admission.datavalues.Role;
import com.kunal.admission.dto.ApplicationRequest;
import com.kunal.admission.model.StudentApplication;
import com.kunal.admission.model.User;
import com.kunal.admission.model.Visitor;
import com.kunal.admission.repository.StudentAppRepository;
import com.kunal.admission.repository.UserRepository;
import com.kunal.admission.repository.VisitorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock StudentAppRepository appRepository;
    @Mock VisitorRepository visitorRepository;
    @Mock UserRepository userRepository;

    @InjectMocks ApplicationService applicationService;

    private static Visitor visitor() {
        Visitor v = new Visitor();
        v.setEmail("ravi@example.com");
        v.setStatus(AdmissionStatus.NEW);
        return v;
    }

    private static ApplicationRequest request(Boolean declarationAccepted) {
        ApplicationRequest r = new ApplicationRequest();
        r.setFullName("Ravi Kumar");
        r.setDeclarationAccepted(declarationAccepted);
        return r;
    }

    @Test
    void submitRequiresDeclaration() {
        assertThatThrownBy(() -> applicationService.submit("ravi@example.com", request(false)))
                .hasMessageContaining("declaration");
        verify(appRepository, never()).save(any());
    }

    @Test
    void submitBlocksSecondApplication() {
        Visitor v = visitor();
        when(visitorRepository.findByEmail("ravi@example.com")).thenReturn(List.of(v));
        when(appRepository.findByVisitor(v)).thenReturn(Optional.of(new StudentApplication()));

        assertThatThrownBy(() -> applicationService.submit("ravi@example.com", request(true)))
                .hasMessageContaining("already submitted");
        verify(appRepository, never()).save(any());
    }

    @Test
    void submitMarksApplicationAndLeadAsApplied() {
        Visitor v = visitor();
        when(visitorRepository.findByEmail("ravi@example.com")).thenReturn(List.of(v));
        when(appRepository.findByVisitor(v)).thenReturn(Optional.empty());
        when(appRepository.save(any(StudentApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        StudentApplication app = applicationService.submit("ravi@example.com", request(true));

        assertThat(app.getStatus()).isEqualTo(AdmissionStatus.APPLIED);
        assertThat(app.getVisitor()).isSameAs(v);
        assertThat(v.getStatus()).isEqualTo(AdmissionStatus.APPLIED);
    }

    @Test
    void approvePromotesApplicantToStudent() {
        Visitor v = visitor();
        StudentApplication app = new StudentApplication();
        app.setVisitor(v);
        User user = new User("Ravi Kumar", "ravi@example.com", "hashed", Role.APPLICANT);
        when(appRepository.findById(7L)).thenReturn(Optional.of(app));
        when(userRepository.findByEmail("ravi@example.com")).thenReturn(Optional.of(user));

        applicationService.approveApplication(7L);

        assertThat(app.getStatus()).isEqualTo(AdmissionStatus.ADMITTED);
        assertThat(v.getStatus()).isEqualTo(AdmissionStatus.ADMITTED);
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        verify(userRepository).save(user);
    }

    @Test
    void rejectDoesNotChangeRole() {
        Visitor v = visitor();
        StudentApplication app = new StudentApplication();
        app.setVisitor(v);
        when(appRepository.findById(7L)).thenReturn(Optional.of(app));

        applicationService.rejectApplication(7L);

        assertThat(app.getStatus()).isEqualTo(AdmissionStatus.REJECTED);
        assertThat(v.getStatus()).isEqualTo(AdmissionStatus.REJECTED);
        verify(userRepository, never()).save(any());
    }

    @Test
    void unknownApplicationIdFails() {
        when(appRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.approveApplication(99L))
                .hasMessageContaining("99");
    }
}
