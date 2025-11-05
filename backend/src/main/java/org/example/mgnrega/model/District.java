package org.example.mgnrega.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "districts")
public class District {
    @Id
    private String code;
    private String name;
    private String state;
    // getters/setters
    public District() {}
    public String getCode(){return code;}
    public void setCode(String c){this.code=c;}
    public String getName(){return name;}
    public void setName(String n){this.name=n;}
    public String getState(){return state;}
    public void setState(String s){this.state=s;}
}
