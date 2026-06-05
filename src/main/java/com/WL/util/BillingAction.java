package com.WL.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a billing action extracted from billing notes.
 */
public class BillingAction {
    
    private ActionType action;
    private CodeType type;
    private String target;
    private String value;
    private String modifier;
    private String modifierTarget;
    private String description;
    private String originalText;
    private String primaryDiagnosis; // ICD code to set as primary diagnosis
    private List<String> primaryDiagnosisTargets; // CPT codes that should have this primary dx
    private String secondaryDiagnosis; // ICD code to set as secondary diagnosis
    private List<String> secondaryDiagnosisTargets; // CPT codes that should have this secondary dx
    
    public BillingAction() {
    }
    
    public ActionType getAction() {
        return action;
    }
    
    public void setAction(ActionType action) {
        this.action = action;
    }
    
    public CodeType getType() {
        return type;
    }
    
    public void setType(CodeType type) {
        this.type = type;
    }
    
    public String getTarget() {
        return target;
    }
    
    public void setTarget(String target) {
        this.target = target;
    }
    
    public String getValue() {
        return value;
    }
    
    public void setValue(String value) {
        this.value = value;
    }
    
    public String getModifier() {
        return modifier;
    }
    
    public void setModifier(String modifier) {
        this.modifier = modifier;
    }
    
    public String getModifierTarget() {
        return modifierTarget;
    }
    
    public void setModifierTarget(String modifierTarget) {
        this.modifierTarget = modifierTarget;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public String getOriginalText() {
        return originalText;
    }
    
    public void setOriginalText(String originalText) {
        this.originalText = originalText;
    }
    
    public String getPrimaryDiagnosis() {
        return primaryDiagnosis;
    }
    
    public void setPrimaryDiagnosis(String primaryDiagnosis) {
        this.primaryDiagnosis = primaryDiagnosis;
    }
    
    public List<String> getPrimaryDiagnosisTargets() {
        return primaryDiagnosisTargets;
    }
    
    public void setPrimaryDiagnosisTargets(List<String> primaryDiagnosisTargets) {
        this.primaryDiagnosisTargets = primaryDiagnosisTargets;
    }
    
    public void addPrimaryDiagnosisTarget(String target) {
        if (this.primaryDiagnosisTargets == null) {
            this.primaryDiagnosisTargets = new ArrayList<>();
        }
        this.primaryDiagnosisTargets.add(target);
    }
    
    public String getSecondaryDiagnosis() {
        return secondaryDiagnosis;
    }
    
    public void setSecondaryDiagnosis(String secondaryDiagnosis) {
        this.secondaryDiagnosis = secondaryDiagnosis;
    }
    
    public List<String> getSecondaryDiagnosisTargets() {
        return secondaryDiagnosisTargets;
    }
    
    public void setSecondaryDiagnosisTargets(List<String> secondaryDiagnosisTargets) {
        this.secondaryDiagnosisTargets = secondaryDiagnosisTargets;
    }
    
    public void addSecondaryDiagnosisTarget(String target) {
        if (this.secondaryDiagnosisTargets == null) {
            this.secondaryDiagnosisTargets = new ArrayList<>();
        }
        this.secondaryDiagnosisTargets.add(target);
    }
    
    @Override
    public String toString() {
        return "BillingAction{" +
                "action=" + action +
                ", type=" + type +
                ", target='" + target + '\'' +
                ", value='" + value + '\'' +
                ", modifier='" + modifier + '\'' +
                ", modifierTarget='" + modifierTarget + '\'' +
                ", description='" + description + '\'' +
                ", originalText='" + originalText + '\'' +
                ", primaryDiagnosis='" + primaryDiagnosis + '\'' +
                ", primaryDiagnosisTargets=" + primaryDiagnosisTargets +
                ", secondaryDiagnosis='" + secondaryDiagnosis + '\'' +
                ", secondaryDiagnosisTargets=" + secondaryDiagnosisTargets +
                '}';
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BillingAction that = (BillingAction) o;
        return action == that.action &&
                type == that.type &&
                Objects.equals(target, that.target) &&
                Objects.equals(value, that.value) &&
                Objects.equals(modifier, that.modifier) &&
                Objects.equals(modifierTarget, that.modifierTarget) &&
                Objects.equals(primaryDiagnosis, that.primaryDiagnosis) &&
                Objects.equals(primaryDiagnosisTargets, that.primaryDiagnosisTargets) &&
                Objects.equals(secondaryDiagnosis, that.secondaryDiagnosis) &&
                Objects.equals(secondaryDiagnosisTargets, that.secondaryDiagnosisTargets);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(action, type, target, value, modifier, modifierTarget, primaryDiagnosis, primaryDiagnosisTargets, secondaryDiagnosis, secondaryDiagnosisTargets);
    }
}

