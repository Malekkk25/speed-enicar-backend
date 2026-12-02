package tn.enicarthage.speedenicar_projet.student.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tn.enicarthage.speedenicar_projet.scolarity.repository.AcademicRecordRepository;
import tn.enicarthage.speedenicar_projet.student.entity.Absence;
import tn.enicarthage.speedenicar_projet.student.entity.AcademicRecord;
import tn.enicarthage.speedenicar_projet.student.entity.StudentProfile;
import tn.enicarthage.speedenicar_projet.student.repository.AbsenceRepository;

@ExtendWith(MockitoExtension.class)
class StudentMetricsServiceTest {

    @Mock
    private AcademicRecordRepository academicRepo;

    @Mock
    private AbsenceRepository absenceRepo;

    @Mock
    private StudentProfile student;

    @InjectMocks
    private StudentMetricsService service;

    private AcademicRecord note(double grade, double max) {
        return AcademicRecord.builder().grade(grade).maxGrade(max).semester("S1").build();
    }

    private Absence absenceDeJours(int jours) {
        LocalDate debut = LocalDate.of(2026, 1, 1);
        return Absence.builder().startDate(debut).endDate(debut.plusDays(jours - 1L)).build();
    }

    // Étape 1 du plan : moyenne de 12, 15 et 9 sur 20
    @Test
    void moyenneAvecTroisNotes() {
        when(academicRepo.findByStudentIdAndDeletedFalseOrderBySemesterAsc(any()))
                .thenReturn(List.of(note(12, 20), note(15, 20), note(9, 20)));

        double moyennePourcent = service.averageGrade(student, null);

        assertEquals(60.0, moyennePourcent, 0.001);                  // résultat du code : en %
        assertEquals(12.0, moyennePourcent / 100 * 20, 0.001);        // équivalent sur 20 (valeur du plan)
    }

    // Étape 2 du plan : aucune note, sans exception
    @Test
    void moyenneSansNoteSansException() {
        when(academicRepo.findByStudentIdAndDeletedFalseOrderBySemesterAsc(any()))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> service.averageGrade(student, null));
        assertEquals(0.0, service.averageGrade(student, null), 0.001);
    }

    // Cas supplémentaire : un barème à 0 ne doit pas provoquer de division par zéro
    @Test
    void noteAvecBaremeZeroEstIgnoree() {
        when(academicRepo.findByStudentIdAndDeletedFalseOrderBySemesterAsc(any()))
                .thenReturn(List.of(note(10, 0), note(15, 20)));

        assertEquals(75.0, service.averageGrade(student, null), 0.001);
    }

    // Étape 3 du plan : valeurs limites de l'absence prolongée (règle du code : durée > 3 jours)
    @ParameterizedTest(name = "{0} jour(s) -> prolongée = {1}")
    @CsvSource({"2,false", "3,false", "4,true", "5,true"})
    void absenceProlongeeSelonDuree(int jours, boolean attendu) {
        assertEquals(jours, absenceDeJours(jours).getDurationInDays());
        assertEquals(attendu, absenceDeJours(jours).isProlonged());
    }
}