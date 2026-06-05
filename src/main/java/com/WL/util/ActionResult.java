package com.WL.util;

/**
 * Represents the result of executing a billing action.
 */
public class ActionResult {
    
    private BillingAction action;
    private boolean success;
    private String message;
    private Object resultData;
    
    public ActionResult() {
    }
    
    public BillingAction getAction() {
        return action;
    }
    
    public void setAction(BillingAction action) {
        this.action = action;
    }
    
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
    
    public Object getResultData() {
        return resultData;
    }
    
    public void setResultData(Object resultData) {
        this.resultData = resultData;
    }
    
    @Override
    public String toString() {
        return "ActionResult{" +
                "action=" + action +
                ", success=" + success +
                ", message='" + message + '\'' +
                '}';
    }
}

