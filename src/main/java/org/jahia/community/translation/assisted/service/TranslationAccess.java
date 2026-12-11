package org.jahia.community.translation.assisted.service;

import org.jahia.api.Constants;
import org.jahia.services.content.JCRNodeWrapper;
import org.jahia.services.content.JCRSessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.ItemNotFoundException;
import javax.jcr.RepositoryException;
import java.util.regex.Pattern;

/**
 * Tells whether the user of a node's session may write the translation of that node in a language.
 */
public final class TranslationAccess {

    private static final Logger logger = LoggerFactory.getLogger(TranslationAccess.class);
    private static final Pattern LANGUAGE = Pattern.compile("[a-zA-Z]{2,8}([_-][a-zA-Z0-9]{1,8})*");

    private TranslationAccess() {
    }

    /**
     * @param node     a node read in the session of the current user
     * @param language the language the translation is written in
     * @return true when the current user may modify the properties of the node in that language, in the edit workspace
     */
    public static boolean canEdit(JCRNodeWrapper node, String language) {
        if (node == null || language == null || !LANGUAGE.matcher(language).matches()) {
            return false;
        }
        try {
            JCRNodeWrapper editNode = Constants.EDIT_WORKSPACE.equals(node.getSession().getWorkspace().getName())
                    ? node
                    : JCRSessionFactory.getInstance().getCurrentUserSession(Constants.EDIT_WORKSPACE).getNodeByIdentifier(node.getIdentifier());
            return editNode.hasPermission(editPermission(language));
        } catch (ItemNotFoundException e) {
            return false;
        } catch (RepositoryException e) {
            if (logger.isWarnEnabled()) {
                logger.warn("Cannot read the edit rights of {} in {}", node.getPath(), language, e);
            }
            return false;
        }
    }

    static String editPermission(String language) {
        return "jcr:modifyProperties_" + Constants.EDIT_WORKSPACE + "_" + language;
    }
}
