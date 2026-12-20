/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author Lenovo
 */
public class UserSession {
    private final String username;
    private final String namaLengkap;
    private final String role; // "Admin" atau "Dosen"

    public UserSession(String u, String n, String r) {
        this.username = u;
        this.namaLengkap = n;
        this.role = r;
    }

    public String getUsername()    { return username; }
    public String getNamaLengkap() { return namaLengkap; }
    public String getRole()        { return role; }
}
