package hospital.departments;

public enum DepartmentName {

    // Main departments
    INTERNAL_MEDICINE,
    PEDIATRICS,
    DERMATOLOGY,
    NEUROLOGY,
    ORTHOPEDICS,
    GENERAL_MEDICINE,
    DENTISTRY,

    // Specialties and subdepartments
    CARDIOLOGY,
    GASTROENTEROLOGY,
    ENDOCRINOLOGY,
    NEPHROLOGY,
    INTERVENTIONAL_CARDIOLOGY,
    PEDIATRIC_CARDIOLOGY;
    
    @Override
    public String toString() {
        return name().replace('_', ' ');
    }
}