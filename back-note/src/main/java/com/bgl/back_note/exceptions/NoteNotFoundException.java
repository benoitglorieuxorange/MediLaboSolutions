package com.bgl.back_note.exceptions;

public class NoteNotFoundException extends RuntimeException{
    public NoteNotFoundException(String id){
        super ("La note n'a pas été trouvée:" + id);
    }
}
