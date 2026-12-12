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
    private static final String EDIT_PERMISSION_PREFIX = "jcr:modifyProperties_" + Constants.EDIT_WORKSPACE + "_";

    private TranslationAccess() {
    }

    /**
     * @param language a value sent as a language
     * @return true when the value has the form of a language code, such as {@code fr} or {@code fr_CA}
     */
    public static boolean isLanguage(String language) {
        return language != null && LANGUAGE.matcher(language).matches();
    }

    /**
     * Reads the permission on the node of the edit workspace. A node of the edit workspace is checked in its own
     * session; a node of another workspace is read again in the edit workspace session of the current user.
     *
     * @param node     a node read in the session of the current user
     * @param language the language the translation is written in
     * @return true when the user may modify the properties of the node in that language, in the edit workspace;
     * false for a null node, a value that is not a language code, or a node that the edit workspace does not hold
     */
    public static boolean canEdit(JCRNodeWrapper node, String language) {
        if (node == null || !isLanguage(language)) {
            return false;
        }
        try {
            JCRNodeWrapper editNode = Constants.EDIT_WORKSPACE.equals(node.getSession().getWorkspace().getName())
                    ? node
                    : JCRSessionFactory.getInstance().getCurrentUserSession(Constants.EDIT_WORKSPACE).getNodeByIdentifier(node.getIdentifier());
            return editNode.hasPermission(EDIT_PERMISSION_PREFIX + language);
        } catch (ItemNotFoundException e) {
            return false;
        } catch (RepositoryException e) {
            if (logger.isWarnEnabled()) {
                logger.warn("Cannot read the edit rights of {} in {}", node.getPath(), language, e);
            }
            return false;
        }
    }
}
