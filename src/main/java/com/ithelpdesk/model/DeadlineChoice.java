package com.ithelpdesk.model;

/** What happens to the SLA deadline when a manager changes the priority. */
public enum DeadlineChoice {
    /** The deadline stays as it is. */
    KEEP,
    /** The SLA time starts again now, with the duration of the new priority. */
    RESTART
}
